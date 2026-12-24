import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { Trash2 } from "lucide-react";
import { api, useData } from "./gateway";
import {
  Load,
  Field,
  form,
  Pager,
  Quantity,
  useStore,
  date,
  money,
  statuses,
} from "./shared";
import { Cover } from "./catalog";
function Lines({ items, edit }) {
  return items.map((i) => (
    <div className="line row" key={i.bookId}>
      <Cover book={i} />
      <div className="grow">
        <Link to={"/books/" + i.bookId}>{i.title}</Link>
        <small>
          {money(i.unitPrice ?? i.price)} × {i.quantity}
        </small>
        {i.note}
      </div>
      {edit && (
        <Quantity
          value={i.quantity}
          max={i.stock}
          change={(q) => edit(i.bookId, q)}
        />
      )}
      <b>{money(i.lineTotal)}</b>
      {edit && (
        <button
          className="plain"
          aria-label={"Xóa " + i.title}
          onClick={() => edit(i.bookId, 0)}
        >
          <Trash2 />
        </button>
      )}
    </div>
  ));
}
function Total({ order: o }) {
  return (
    <div>
      <p className="row spread">
        Tiền sách <span>{money(o.subtotal)}</span>
      </p>
      <p className="row spread">
        Phí giao hàng <span>{money(o.shippingFee)}</span>
      </p>
      <p className="row spread">
        Giảm giá {o.promotionCode}
        <span>−{money(o.discount)}</span>
      </p>
      <b className="row spread line">
        Tổng cộng <span>{money(o.total)}</span>
      </b>
    </div>
  );
}
export function Cart() {
  const { cart, run, refresh, busy } = useStore(),
    nav = useNavigate();
  const [preview, set] = useState(null),
    [code, input] = useState("");
  function edit(id, q) {
    run(async () => {
      await api(
        "/cart/items/" + id,
        q ? "PUT" : "DELETE",
        q ? { quantity: q } : undefined,
      );
      set(null);
      refresh();
    });
  }
  function check() {
    run(async () =>
      set(await api("/orders/preview", "POST", { promotionCode: code.trim() })),
    );
  }
  function place(e) {
    const body = form(e);
    run(async () => {
      try {
        const payload = {
          ...body,
          paymentMethod: "COD",
          expectedTotal: preview.total,
          promotionCode: preview.promotion?.applied ? code.trim() : null,
        };
        const serialized = JSON.stringify(payload);
        let attempt = JSON.parse(
          sessionStorage.getItem("checkout-attempt") || "null",
        );
        if (!attempt || attempt.payload !== serialized) {
          attempt = { payload: serialized, key: crypto.randomUUID() };
          sessionStorage.setItem("checkout-attempt", JSON.stringify(attempt));
        }
        const result = await api("/orders", "POST", payload, {
          "Idempotency-Key": attempt.key,
        });
        sessionStorage.removeItem("checkout-attempt");
        refresh();
        nav("/orders/" + result.id, { replace: true });
      } catch (err) {
        if ([400, 409].includes(err.status)) {
          sessionStorage.removeItem("checkout-attempt");
          set(null);
          refresh();
        }
        throw err;
      }
    }, "Đặt hàng thành công");
  }
  return (
    <>
      <h1>Giỏ hàng</h1>
      <Load state={cart}>
        {(c) =>
          !c.items.length ? (
            <p>
              Giỏ hàng đang trống. <Link to="/books">Chọn sách</Link>
            </p>
          ) : (
            <div className="split">
              <section>
                <Lines
                  items={
                    preview?.items.map((i) => ({
                      ...i,
                      stock:
                        c.items.find((x) => x.bookId === i.bookId)?.stock ?? 0,
                    })) || c.items
                  }
                  edit={edit}
                />
              </section>
              <aside className="panel">
                <h2>Thanh toán</h2>
                <label>
                  Mã giảm giá
                  <input
                    value={code}
                    onChange={(e) => {
                      input(e.target.value);
                      set(null);
                    }}
                  />
                </label>
                {!preview ? (
                  <>
                    <b>Tạm tính {money(c.subtotal)}</b>
                    {c.hasUnavailable && (
                      <p>Hãy điều chỉnh các sách không đủ hàng.</p>
                    )}
                    <button disabled={busy || c.hasUnavailable} onClick={check}>
                      Xem trước đơn hàng
                    </button>
                  </>
                ) : (
                  <>
                    {preview.promotion?.message && (
                      <p>{preview.promotion.message}</p>
                    )}
                    <Total order={preview} />
                    {preview.problems?.length ? (
                      preview.problems.join(". ")
                    ) : (
                      <form onSubmit={place}>
                        <Field
                          name="recipientName"
                          label="Người nhận"
                          value={preview.recipientName}
                        />
                        <Field
                          name="recipientPhone"
                          label="Điện thoại"
                          type="tel"
                          pattern="0[0-9]{9}"
                          value={preview.recipientPhone}
                        />
                        <Field
                          name="shippingAddress"
                          label="Địa chỉ giao hàng"
                          minLength={10}
                          value={preview.shippingAddress}
                        />
                        <Field
                          type="textarea"
                          name="note"
                          label="Ghi chú"
                          optional
                        />
                        <p>Thanh toán khi nhận hàng (COD)</p>
                        <button disabled={busy}>
                          Đặt hàng · {money(preview.total)}
                        </button>
                      </form>
                    )}
                  </>
                )}
              </aside>
            </div>
          )
        }
      </Load>
    </>
  );
}
export function Orders() {
  const [page, set] = useState(0),
    [status, filter] = useState(""),
    list = useData(
      "/orders?page=" + page + (status ? "&status=" + status : ""),
    );
  return (
    <>
      <h1>Đơn hàng của tôi</h1>
      <div className="tabs">
        {Object.entries({ "": "Tất cả", ...statuses }).map(([key, v]) => (
          <button
            key={key}
            aria-pressed={status === key}
            onClick={() => {
              filter(key);
              set(0);
            }}
          >
            {v}
          </button>
        ))}
      </div>
      <Load state={list}>
        {(d) => (
          <>
            {!d.content.length && <p>Chưa có đơn hàng.</p>}
            {d.content.map((o) => (
              <Link className="row line" key={o.id} to={"/orders/" + o.id}>
                <div className="grow">
                  {o.firstTitle}
                  <small>
                    {o.code} · {date(o.createdAt)}
                  </small>
                </div>
                {statuses[o.status]} <b>{money(o.total)}</b>
              </Link>
            ))}
            <Pager data={d} change={set} />
          </>
        )}
      </Load>
    </>
  );
}
export function Order({ admin = false }) {
  const { id } = useParams(),
    url = (admin ? "/admin" : "") + "/orders/" + id,
    state = useData(url),
    { busy, run } = useStore();
  return (
    <Load state={state}>
      {(o) => (
        <>
          <Link to={admin ? "/admin/orders" : "/orders"}>← Đơn hàng</Link>
          <h1>{o.code}</h1>
          <p>
            {statuses[o.status]} · {date(o.createdAt)}
          </p>
          <div className="split">
            <div>
              <Lines items={o.items} />
              <Total order={o} />
            </div>
            <div className="panel">
              <h2>Giao hàng COD</h2>
              {o.recipientName} · {o.recipientPhone}
              <p>{o.shippingAddress}</p>
              {o.note}
              {o.cancelReason && <p>Lý do hủy: {o.cancelReason}</p>}
              {(admin ? o.nextStatuses?.length > 0 : o.cancellable) && (
                <form
                  onSubmit={(e) => {
                    const body = form(e);
                    if (
                      confirm(
                        "Xác nhận " +
                          (admin ? statuses[body.status] : "hủy đơn") +
                          "?",
                      )
                    )
                      run(async () => {
                        await api(
                          url + (admin ? "/status" : "/cancel"),
                          admin ? "PATCH" : "POST",
                          body,
                        );
                        state.retry();
                      }, "Đã cập nhật đơn hàng");
                  }}
                >
                  {admin && (
                    <Field
                      name="status"
                      label="Chuyển trạng thái"
                      options={Object.fromEntries(
                        o.nextStatuses.map((k) => [k, statuses[k]]),
                      )}
                    />
                  )}
                  <Field optional name="reason" label="Lý do nếu hủy đơn" />
                  <button disabled={busy}>
                    {admin ? "Cập nhật đơn" : "Hủy đơn hàng"}
                  </button>
                </form>
              )}
            </div>
          </div>
        </>
      )}
    </Load>
  );
}
