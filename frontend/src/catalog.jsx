import { Link, useParams, useSearchParams } from "react-router-dom";
import { useState } from "react";
import { ArrowRight, Heart, ShoppingBag, Star } from "lucide-react";
import { api, useData } from "./gateway";
import {
  Load,
  Field,
  form,
  Pager,
  Price,
  Quantity,
  useStore,
  date,
} from "./shared";

export function Cover({ book: b }) {
  const [failed, set] = useState(false);
  return b.imageUrl && !failed ? (
    <img
      className="cover"
      src={b.imageUrl}
      alt={b.title}
      onError={() => set(true)}
    />
  ) : (
    <div className="fallback">
      {b.title}
      <small>{b.author}</small>
    </div>
  );
}
function Favorite({ book, known, waiting = false }) {
  const { user, run, login, refresh, version, busy } = useStore();
  const state = useData(
    user && known == null && !waiting ? "/favorites/" + book.id : null,
    version,
  );
  const active = known ?? state.data?.favorite;
  return (
    <button
      className="heart"
      disabled={busy || (!!user && active == null)}
      title={state.error?.message}
      aria-label={(active ? "Bỏ yêu thích " : "Yêu thích ") + book.title}
      aria-pressed={!!active}
      onClick={() =>
        !user
          ? login()
          : run(
              async () => {
                await api("/favorites/" + book.id, active ? "DELETE" : "POST");
                refresh();
              },
              active ? "Đã bỏ khỏi yêu thích" : "Đã lưu vào yêu thích",
            )
      }
    >
      <Heart fill={active ? "currentColor" : "none"} />
    </button>
  );
}
function Shelf({ books, known = false }) {
  const { user, version } = useStore();
  const saved = useData(user && !known ? "/favorites?size=50" : null, version);
  const ids = new Set(saved.data?.content.map((b) => b.id));
  // Only request individual status when the first page cannot answer.
  function favorite(id) {
    if (known || ids.has(id)) return true;
    return saved.data?.last ? false : undefined;
  }
  return books.length ? (
    <div className="shelf">
      {books.map((b) => (
        <article key={b.id}>
          <Link to={"/books/" + b.id}>
            <div className="art">
              <Cover book={b} />
            </div>
            <strong>{b.title}</strong>
          </Link>
          <Favorite
            book={b}
            known={favorite(b.id)}
            waiting={!saved.data && !saved.error}
          />
          <small>{b.author}</small>
          <Price book={b} />
          {(!b.stock || b.available === false) && <small>Hết hàng</small>}
        </article>
      ))}
    </div>
  ) : (
    <p>
      {known ? "Bạn chưa lưu cuốn sách nào." : "Không tìm thấy sách phù hợp."}{" "}
      <Link to="/books">Xem tất cả sách</Link>
    </p>
  );
}
export function Catalog({ home = false, favorites = false }) {
  const { categories, version } = useStore(),
    [params, set] = useSearchParams(),
    collections = useData("/collections");
  const collection = params.get("collection"),
    page = params.get("page") || 0;
  const list = useData(
    favorites
      ? "/favorites?size=15&page=" + page
      : collection
        ? "/collections/" + collection + "/books?size=15&page=" + page
        : "/books?size=" + (home ? 10 : 15) + "&" + params,
    favorites ? version : 0,
  );
  const change = (values) =>
    set(Object.fromEntries(Object.entries(values).filter(([, v]) => v !== "")));
  return (
    <>
      {home && (
        <section className="hero">
          <div>
            <h1>
              Bởi vì sách
              <br />
              là thế giới.
            </h1>
            <Link className="btn" to="/books">
              Khám phá tủ sách <ArrowRight />
            </Link>
          </div>
        </section>
      )}
      <div className="row spread heading">
        <h2>
          {home
            ? "Sách mới về"
            : favorites
              ? "Sách yêu thích"
              : params.get("q")
                ? "Kết quả cho “" + params.get("q") + "”"
                : "Tủ sách"}
        </h2>
        {home && (
          <Link className="row" to="/books">
            Xem tất cả <ArrowRight />
          </Link>
        )}
      </div>
      {!home && !favorites && (
        <>
          <div className="tabs">
            <button aria-pressed={!collection} onClick={() => set({})}>
              Tất cả sách
            </button>
            {collections.data?.map((c) => (
              <button
                key={c.id}
                aria-pressed={collection === String(c.id)}
                onClick={() => set({ collection: c.id })}
              >
                {c.name}
              </button>
            ))}
          </div>
          {!collection && (
            <form
              key={params.toString()}
              className="filters"
              onSubmit={(e) => change({ ...form(e), q: params.get("q") || "" })}
            >
              <Field
                name="categoryId"
                value={params.get("categoryId")}
                label="Danh mục"
                optional
                options={{
                  "": "Tất cả",
                  ...Object.fromEntries(categories.map((c) => [c.id, c.name])),
                }}
              />
              <Field
                name="sort"
                value={params.get("sort")}
                label="Sắp xếp"
                optional
                options={{
                  "": "Mới nhất",
                  price_asc: "Giá tăng dần",
                  price_desc: "Giá giảm dần",
                  title: "Tên A–Z",
                }}
              />
              {["minPrice", "maxPrice"].map((k, i) => (
                <Field
                  key={k}
                  optional
                  type="number"
                  min="0"
                  name={k}
                  value={params.get(k)}
                  label={i ? "Đến giá (đ)" : "Từ giá (đ)"}
                />
              ))}
              <label className="row">
                <input
                  name="inStock"
                  type="checkbox"
                  value="true"
                  defaultChecked={!!params.get("inStock")}
                />
                Còn hàng
              </label>
              <button>Lọc sách</button>
            </form>
          )}
        </>
      )}
      <Load state={list}>
        {(d) => (
          <>
            <Shelf books={d.content} known={favorites} />
            {!home && (
              <Pager
                data={d}
                change={(page) =>
                  change({ ...Object.fromEntries(params), page })
                }
              />
            )}
          </>
        )}
      </Load>
    </>
  );
}
export function Detail() {
  const { id } = useParams(),
    book = useData("/books/" + id),
    [quantity, set] = useState(1);
  const { user, run, busy, login, refresh } = useStore();
  return (
    <Load state={book}>
      {(b) => (
        <>
          <Link to="/books">← Tủ sách</Link>
          <div className="split detail">
            <div className="art">
              <Cover book={b} />
            </div>
            <section>
              <small>{b.categoryName}</small>
              <h1>{b.title}</h1>
              <Link to={"/books?q=" + encodeURIComponent(b.author)}>
                {b.author}
              </Link>
              <p>
                <Price book={b} />
              </p>
              <div className="row">
                <Quantity value={quantity} max={b.stock} change={set} />
                <button
                  disabled={!b.stock || busy}
                  onClick={() =>
                    !user
                      ? login()
                      : run(async () => {
                          await api("/cart/items", "POST", {
                            bookId: b.id,
                            quantity,
                          });
                          refresh();
                        }, "Đã thêm vào giỏ hàng")
                  }
                >
                  <ShoppingBag />
                  {b.stock ? "Thêm vào giỏ" : "Hết hàng"}
                </button>
                <Favorite book={b} />
              </div>
              <p>{b.description}</p>
              <small>
                {[
                  b.publisher,
                  b.publishedYear,
                  b.pages && b.pages + " trang",
                  b.dimensions,
                  b.isbn && "ISBN " + b.isbn,
                ]
                  .filter(Boolean)
                  .join(" · ")}
              </small>
            </section>
          </div>
          <Reviews id={id} />
          {b.sameAuthor?.length > 0 && (
            <>
              <h2>Cùng tác giả</h2>
              <Shelf books={b.sameAuthor} />
            </>
          )}
        </>
      )}
    </Load>
  );
}
function Reviews({ id }) {
  const { user, run, busy } = useStore(),
    [page, set] = useState(0),
    [rating, filter] = useState("");
  const state = useData(
      "/books/" +
        id +
        "/reviews?page=" +
        page +
        (rating ? "&rating=" + rating : ""),
    ),
    elig = useData(user ? "/reviews/eligibility?bookId=" + id : null);
  const stars = { 5: "5 sao", 4: "4 sao", 3: "3 sao", 2: "2 sao", 1: "1 sao" };
  return (
    <section className="reviews">
      <div className="row spread">
        <h2>Đánh giá</h2>
        <select
          aria-label="Lọc sao"
          value={rating}
          onChange={(e) => {
            filter(e.target.value);
            set(0);
          }}
        >
          <option value="">Tất cả</option>
          {Object.keys(stars).map((k) => (
            <option key={k} value={k}>
              {stars[k]}
            </option>
          ))}
        </select>
      </div>
      {elig.data?.eligible ? (
        <form
          className="panel"
          onSubmit={(e) => {
            const body = form(e);
            run(async () => {
              await api("/reviews", "POST", {
                ...body,
                rating: +body.rating,
                bookId: +id,
              });
              state.retry();
              elig.retry();
            }, "Đã lưu đánh giá");
          }}
        >
          <Field
            label="Điểm"
            name="rating"
            options={stars}
            value={elig.data.existing?.rating || 5}
          />
          <Field
            type="textarea"
            optional
            name="content"
            label="Cảm nhận của bạn"
            value={elig.data.existing?.content}
          />
          <button disabled={busy}>Lưu đánh giá</button>
        </form>
      ) : (
        <p>{elig.data?.reason}</p>
      )}
      <Load state={state}>
        {(d) => (
          <>
            <p className="row">
              <Star />
              {d.summary.average} / 5 · {d.summary.count} đánh giá
            </p>
            {d.reviews.content.map((r) => (
              <div key={r.id} className="line">
                <b>
                  {r.reviewerName} · {r.rating} sao
                </b>
                <small>{date(r.createdAt)}</small>
                {r.content}
              </div>
            ))}
            <Pager data={d.reviews} change={set} />
          </>
        )}
      </Load>
    </section>
  );
}
