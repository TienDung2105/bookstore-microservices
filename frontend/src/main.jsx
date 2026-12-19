import { createRoot } from "react-dom/client";
import { useState, useEffect, useRef, lazy, Suspense } from "react";
import {
  BrowserRouter,
  Routes,
  Route,
  Link,
  NavLink,
  Navigate,
  useLocation,
  useNavigate,
} from "react-router-dom";
import {
  BookOpen,
  Search,
  Heart,
  UserRound,
  ShoppingBag,
  X,
} from "lucide-react";
import { useSession, useData } from "./gateway";
import { Store, useStore, form } from "./shared";
import { Auth, Account } from "./identity";
import { Catalog, Detail } from "./catalog";
import { Orders, Order, Cart } from "./orders";
import "./style.css";
const Admin = lazy(() => import("./admin"));
function Header() {
  const { user, categories, cart } = useStore(),
    nav = useNavigate(),
    loc = useLocation();
  const params = new URLSearchParams(loc.search);
  return (
    <header>
      <div className="wrap row top">
        <Link className="brand row" to="/">
          <BookOpen />
          Nhã Nam
        </Link>
        <form
          className="search"
          key={loc.search}
          onSubmit={(e) => {
            const q = form(e).q.trim();
            nav(q ? "/books?q=" + encodeURIComponent(q) : "/books");
          }}
        >
          <input
            name="q"
            aria-label="Tìm sách"
            defaultValue={params.get("q") || ""}
            placeholder="Tìm sách, tác giả…"
          />
          <button aria-label="Tìm kiếm">
            <Search />
          </button>
        </form>
        <div className="row actions">
          <Link aria-label="Yêu thích" to="/favorites">
            <Heart />
          </Link>
          <Link aria-label="Giỏ hàng" to="/cart">
            <ShoppingBag />
            {cart.data?.totalQuantity > 0 && (
              <sup>{cart.data.totalQuantity}</sup>
            )}
          </Link>
          <Link
            aria-label={user ? "Tài khoản" : "Đăng nhập"}
            className="row"
            to={user ? "/account" : "/login"}
          >
            <UserRound />
            <span>{user ? "Tài khoản" : "Đăng nhập"}</span>
          </Link>
        </div>
      </div>
      <nav className="wrap row menu">
        <NavLink to="/">Trang chủ</NavLink>
        <Link
          className={
            loc.pathname === "/books" && !params.has("categoryId")
              ? "active"
              : ""
          }
          to="/books"
        >
          Tất cả sách
        </Link>
        {user && <NavLink to="/orders">Đơn hàng</NavLink>}
        {user?.role === "ADMIN" && (
          <NavLink to="/admin/statistics">Quản trị</NavLink>
        )}
        {categories.map((c) => (
          <Link
            className={
              params.get("categoryId") === String(c.id) ? "active" : ""
            }
            key={c.id}
            to={"/books?categoryId=" + c.id}
          >
            {c.name}
          </Link>
        ))}
      </nav>
    </header>
  );
}
function App() {
  const user = useSession()?.user;
  return <Shell key={user?.id || "guest"} user={user} />;
}
function Shell({ user }) {
  const loc = useLocation(),
    nav = useNavigate(),
    [version, set] = useState(0),
    [toast, notify] = useState(""),
    [busy, lock] = useState(false),
    pending = useRef(false);
  const categories = useData("/categories", version),
    cart = useData(user ? "/cart" : null, version);
  const back = loc.pathname + loc.search;
  const login = () => nav("/login", { state: { back } });
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [back]);
  useEffect(() => {
    if (toast) {
      const timer = setTimeout(() => notify(""), 5500);
      return () => clearTimeout(timer);
    }
  }, [toast]);
  async function run(work, message) {
    if (pending.current) return;
    pending.current = true;
    lock(true);
    notify("");
    try {
      await work();
      if (message) notify(message);
    } catch (e) {
      notify(e.message);
    } finally {
      pending.current = false;
      lock(false);
    }
  }
  function guard(page, admin = false) {
    return !user ? (
      <Navigate replace to="/login" state={{ back }} />
    ) : admin && user.role !== "ADMIN" ? (
      <p>Bạn không có quyền quản trị.</p>
    ) : (
      page
    );
  }
  return (
    <Store.Provider
      value={{
        user,
        cart,
        categories: categories.data || [],
        login,
        busy,
        run,
        version,
        refresh: () => set((n) => n + 1),
      }}
    >
      <Header />
      <main className="wrap">
        <Suspense fallback={<p>Đang tải…</p>}>
          <Routes>
            <Route path="/" element={<Catalog home />} />
            <Route path="/books" element={<Catalog />} />
            <Route path="/books/:id" element={<Detail key={loc.pathname} />} />
            {["login", "register", "forgot", "reset"].map((mode) => (
              <Route
                key={mode}
                path={"/" + mode}
                element={
                  user ? (
                    <Navigate to={loc.state?.back || "/"} replace />
                  ) : (
                    <Auth key={mode} mode={mode} />
                  )
                }
              />
            ))}
            <Route path="/favorites" element={guard(<Catalog favorites />)} />
            <Route path="/account" element={guard(<Account />)} />
            <Route path="/cart" element={guard(<Cart />)} />
            <Route path="/orders" element={guard(<Orders />)} />
            <Route path="/orders/:id" element={guard(<Order />)} />
            <Route
              path="/admin"
              element={<Navigate replace to="/admin/statistics" />}
            />
            <Route path="/admin/:group" element={guard(<Admin />, true)} />
            <Route
              path="/admin/orders/:id"
              element={guard(<Order admin />, true)}
            />
            <Route
              path="*"
              element={<Link to="/">Không tìm thấy trang. Về trang chủ</Link>}
            />
          </Routes>
        </Suspense>
      </main>
      {toast && (
        <div className="toast row" role="alert">
          {toast}
          <button aria-label="Đóng" onClick={() => notify("")}>
            <X />
          </button>
        </div>
      )}
    </Store.Provider>
  );
}
createRoot(document.getElementById("root")).render(
  <BrowserRouter>
    <App />
  </BrowserRouter>,
);
