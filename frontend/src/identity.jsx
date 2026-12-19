import { Link, useNavigate, useLocation } from "react-router-dom";
import { api, save, useData, logout } from "./gateway";
import { Field, Load, form, useStore } from "./shared";
const titles = {
  login: "Đăng nhập",
  register: "Đăng ký",
  forgot: "Quên mật khẩu",
  reset: "Đặt lại mật khẩu",
};
export function Auth({ mode }) {
  const { run, busy } = useStore(),
    nav = useNavigate(),
    loc = useLocation();
  const login = mode === "login",
    forgot = mode === "forgot",
    reset = mode === "reset";
  function submit(e) {
    const data = form(e);
    run(
      async () => {
        const result = await api(
          "/auth/" + (forgot || reset ? mode + "-password" : mode),
          "POST",
          data,
        );
        if (login) {
          save(result);
          nav(loc.state?.back || "/", { replace: true });
        } else if (forgot)
          nav("/reset", { state: { ...loc.state, email: data.email } });
        else nav("/login", { state: { ...loc.state, email: data.email } });
      },
      login
        ? ""
        : forgot
          ? "Nếu email đã đăng ký, hãy kiểm tra mã OTP."
          : reset
            ? "Đã đặt lại mật khẩu"
            : "Đăng ký thành công. Bạn có thể đăng nhập.",
    );
  }
  return (
    <form className="panel narrow" onSubmit={submit}>
      <h1>{titles[mode]}</h1>
      {login ? (
        <Field
          label="Email hoặc số điện thoại"
          name="identifier"
          value={loc.state?.email}
          autoComplete="username"
        />
      ) : (
        <Field
          label="Email"
          type="email"
          name="email"
          value={loc.state?.email}
        />
      )}
      {reset && (
        <Field
          label="Mã OTP gồm 6 chữ số"
          name="otp"
          inputMode="numeric"
          pattern="[0-9]{6}"
        />
      )}
      {!forgot && (
        <Field
          label={login ? "Mật khẩu" : "Mật khẩu mới (8–72 ký tự, có chữ và số)"}
          name={reset ? "newPassword" : "password"}
          type="password"
          autoComplete={login ? "current-password" : "new-password"}
        />
      )}
      {mode === "register" && (
        <Field
          name="confirmPassword"
          label="Nhập lại mật khẩu"
          type="password"
          autoComplete="new-password"
        />
      )}
      <button disabled={busy}>{forgot ? "Gửi mã OTP" : titles[mode]}</button>
      <div className="row spread">
        {login ? (
          <>
            <Link state={loc.state} to="/register">
              Tạo tài khoản
            </Link>
            <Link state={loc.state} to="/forgot">
              Quên mật khẩu?
            </Link>
          </>
        ) : (
          <Link state={loc.state} to="/login">
            Về đăng nhập
          </Link>
        )}
        {reset && (
          <Link state={loc.state} to="/forgot">
            Gửi lại mã
          </Link>
        )}
      </div>
    </form>
  );
}
export function Account() {
  const { run, busy } = useStore(),
    me = useData("/me"),
    nav = useNavigate();
  return (
    <Load state={me}>
      {(p) => (
        <div className="split">
          <form
            className="panel"
            onSubmit={(e) => {
              const body = form(e);
              run(async () => {
                await api("/me", "PUT", body);
                me.retry();
              }, "Đã cập nhật hồ sơ");
            }}
          >
            <h1>Hồ sơ của tôi</h1>
            <Field label="Họ tên" name="fullName" value={p.fullName} />
            <Field name="email" label="Email" type="email" value={p.email} />
            <Field optional label="Điện thoại" name="phone" value={p.phone} />
            <Field
              optional
              label="Địa chỉ"
              type="textarea"
              name="address"
              value={p.address}
            />
            <button disabled={busy}>Lưu hồ sơ</button>
          </form>
          <form
            className="panel"
            onSubmit={(e) => {
              const body = form(e);
              run(async () => {
                await api("/me/password", "PUT", body);
                save(null);
                nav("/login");
              }, "Đã đổi mật khẩu. Vui lòng đăng nhập lại.");
            }}
          >
            <h2>Đổi mật khẩu</h2>
            <Field
              type="password"
              name="currentPassword"
              label="Mật khẩu hiện tại"
            />
            <Field
              type="password"
              name="newPassword"
              label="Mật khẩu mới (8–72 ký tự, có chữ và số)"
            />
            <button disabled={busy}>Đổi mật khẩu</button>
            <button
              type="button"
              className="plain"
              onClick={() =>
                run(async () => {
                  await logout();
                  nav("/");
                })
              }
            >
              Đăng xuất
            </button>
          </form>
        </div>
      )}
    </Load>
  );
}
