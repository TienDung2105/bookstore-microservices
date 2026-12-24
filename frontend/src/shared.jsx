import { createContext, useContext } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
export const Store = createContext(null);
export const useStore = () => useContext(Store);
export const money = (n) =>
  new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(
    n,
  );
export const date = (d) => new Date(d).toLocaleDateString("vi-VN");
export const form = (e) => {
  e.preventDefault();
  return Object.fromEntries(new FormData(e.currentTarget));
};
export function Load({ state, children }) {
  if (state.error)
    return (
      <div role="alert">
        {state.error.message} <button onClick={state.retry}>Thử lại</button>
      </div>
    );
  return state.data == null ? (
    <p role="status">Đang tải…</p>
  ) : (
    children(state.data)
  );
}
export function Field({
  label,
  name,
  value,
  type = "text",
  optional = false,
  options,
  ...props
}) {
  const attr = {
    name,
    defaultValue: value ?? "",
    required: !optional,
    ...props,
  };
  return (
    <label>
      {label}
      {options ? (
        <select {...attr}>
          {Object.entries(options).map(([k, v]) => (
            <option key={k} value={k}>
              {v}
            </option>
          ))}
        </select>
      ) : type === "textarea" ? (
        <textarea {...attr} />
      ) : (
        <input type={type} {...attr} />
      )}
    </label>
  );
}
export function Pager({ data, change }) {
  return (
    data.totalPages > 1 && (
      <div className="row pager">
        <button
          aria-label="Trang trước"
          disabled={!data.page}
          onClick={() => change(data.page - 1)}
        >
          <ChevronLeft />
        </button>
        {data.page + 1} / {data.totalPages}
        <button
          aria-label="Trang sau"
          disabled={data.last}
          onClick={() => change(data.page + 1)}
        >
          <ChevronRight />
        </button>
      </div>
    )
  );
}
export function Price({ book: b }) {
  return (
    <span className="price">
      {money(b.price)}{" "}
      {b.listPrice > b.price && <del>{money(b.listPrice)}</del>}
    </span>
  );
}
export const statuses = {
  CANCELLING: "Đang hoàn tác hủy đơn",
  PENDING: "Chờ xác nhận",
  CONFIRMED: "Đã xác nhận",
  SHIPPING: "Đang giao",
  COMPLETED: "Hoàn thành",
  CANCELLED: "Đã hủy",
};
export function Quantity({ value, max, change }) {
  return (
    <div className="quantity row">
      <button
        aria-label="Giảm số lượng"
        disabled={value <= 1}
        onClick={() => change(value - 1)}
      >
        −
      </button>
      {value}
      <button
        aria-label="Tăng số lượng"
        disabled={value >= Math.min(max, 99)}
        onClick={() => change(value + 1)}
      >
        +
      </button>
    </div>
  );
}
