import { useState } from "react";
import { Link, NavLink, useParams, Navigate } from "react-router-dom";
import { api, useData } from "./gateway";
import {
  Load,
  Field,
  form,
  Pager,
  useStore,
  money,
  date,
  statuses,
} from "./shared";
const groups = {
  statistics: "Thống kê",
  orders: "Đơn hàng",
  books: "Sách",
  categories: "Danh mục",
  inventory: "Tồn kho",
  promotions: "Khuyến mãi",
  users: "Tài khoản",
};
const bookStatus = {
  ACTIVE: "Đang bán",
  DRAFT: "Bản nháp",
  INACTIVE: "Ngừng bán",
};
const levels = { OUT: "Hết hàng", LOW: "Sắp hết", OK: "Đủ hàng" };
const states = {
  RUNNING: "Đang chạy",
  UPCOMING: "Sắp chạy",
  EXPIRED: "Hết hạn",
  DISABLED: "Đã tắt",
  EXHAUSTED: "Hết lượt",
};
const active = { true: "Hoạt động", false: "Đã tắt" };
const filters = {
  orders: ["status", Object.fromEntries(Object.entries(statuses).filter(([key]) => key !== "CANCELLING"))],
  books: ["status", bookStatus],
  inventory: ["level", levels],
  promotions: ["state", states],
  users: ["active", active],
};
const labels = {
  title: "Tên sách",
  author: "Tác giả",
  price: "Giá bán",
  stock: "Tồn kho",
  listPrice: "Giá bìa",
  isbn: "ISBN",
  publisher: "Nhà xuất bản",
  publishedYear: "Năm xuất bản",
  description: "Mô tả",
  imageUrl: "URL bìa",
  pages: "Số trang",
  dimensions: "Kích thước",
  ageGroup: "Độ tuổi",
  categoryId: "Danh mục",
  status: "Trạng thái",
  lowStockThreshold: "Ngưỡng cảnh báo",
  name: "Tên",
  active: "Trạng thái",
  code: "Mã",
  discountType: "Loại giảm",
  amount: "Mức giảm",
  maxDiscount: "Giảm tối đa",
  minOrder: "Đơn tối thiểu",
  usageLimit: "Giới hạn lượt",
  startsAt: "Bắt đầu",
  endsAt: "Kết thúc",
};
const columns = {
  books:
    "title author categoryId status price listPrice stock isbn publisher publishedYear imageUrl pages dimensions ageGroup description",
  categories: "name description active",
  inventory: "stock lowStockThreshold price listPrice",
  promotions:
    "code name discountType amount startsAt endsAt maxDiscount minOrder usageLimit active",
};
function localTime(v) {
  const d = new Date(v);
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 16);
}
function Editor({ group, item, close, done }) {
  const { busy, run } = useStore(),
    cats = useData(group === "books" ? "/admin/categories" : null);
  const options = {
    active,
    status: bookStatus,
    discountType: { percent: "Phần trăm", fixed: "Số tiền" },
    categoryId: {
      "": "Chưa phân loại",
      ...Object.fromEntries((cats.data || []).map((c) => [c.id, c.name])),
    },
  };
  function submit(e) {
    const body = form(e);
    for (const k of Object.keys(body)) {
      if (body[k] === "") body[k] = null;
      else if (k === "active") body[k] = body[k] === "true";
      else if (k.endsWith("At")) body[k] = new Date(body[k]).toISOString();
      else if (numeric(k)) body[k] = Number(body[k]);
    }
    run(async () => {
      await api(
        "/admin/" + group + (item.id ? "/" + item.id : ""),
        group === "inventory" ? "PATCH" : item.id ? "PUT" : "POST",
        body,
      );
      done();
    }, "Đã lưu thay đổi");
  }
  const numeric = (k) =>
    "price stock listPrice publishedYear pages categoryId lowStockThreshold amount maxDiscount minOrder usageLimit"
      .split(" ")
      .includes(k);
  if (group === "books" && !cats.data)
    return <Load state={cats}>{() => null}</Load>;
  return (
    <form className="panel" onSubmit={submit}>
      <h2>
        {item.id ? "Cập nhật" : "Thêm mới"} ·{" "}
        {item.title || item.name || groups[group]}
      </h2>
      <div className="fields">
        {columns[group].split(" ").map((k) => (
          <Field
            key={k}
            name={k}
            label={labels[k]}
            optional={
              ![
                "title",
                "author",
                "stock",
                "price",
                "name",
                "code",
                "amount",
                "startsAt",
                "endsAt",
                "discountType",
                "active",
                "status",
              ].includes(k)
            }
            options={options[k]}
            type={
              numeric(k)
                ? "number"
                : k.endsWith("At")
                  ? "datetime-local"
                  : k === "description"
                    ? "textarea"
                    : "text"
            }
            value={
              k.endsWith("At") && item[k]
                ? localTime(item[k])
                : (item[k] ?? (k === "active" ? "true" : ""))
            }
            min={numeric(k) ? 0 : undefined}
            step={numeric(k) ? "any" : undefined}
          />
        ))}
      </div>
      <div className="row">
        <button disabled={busy}>Lưu thay đổi</button>
        <button type="button" className="plain" onClick={close}>
          Quay lại
        </button>
      </div>
    </form>
  );
}
function Report() {
  const [query, set] = useState(""),
    report = useData("/admin/statistics" + query);
  return (
    <>
      <form
        className="filters"
        onSubmit={(e) => set("?" + new URLSearchParams(form(e)))}
      >
        <Field label="Từ ngày" name="from" type="date" />
        <Field label="Đến ngày" name="to" type="date" />
        <button>Xem báo cáo</button>
      </form>
      <Load state={report}>
        {(d) => (
          <>
            <p>
              {date(d.from)} – {date(d.to)}
            </p>
            <div className="split">
              <div className="panel">
                <h2>{money(d.revenue)}</h2>Doanh thu từ {d.completedOrders} đơn
                hoàn thành<small>Kỳ trước {money(d.previousRevenue)}</small>
                <div>
                  {d.booksSold} cuốn đã bán · {d.newCustomers} khách mới
                </div>
                {Object.entries(d.statusCounts).map(([k, v]) => (
                  <div className="row spread" key={k}>
                    {statuses[k]}
                    <b>{v}</b>
                  </div>
                ))}
              </div>
              <div className="panel">
                <h2>Sách bán chạy</h2>
                {!d.topBooks.length && "Chưa có sách bán ra."}
                {d.topBooks.map((b) => (
                  <div key={b.bookId} className="row spread">
                    {b.title}
                    <b>{b.quantity} cuốn</b>
                  </div>
                ))}
                <Link to="/admin/inventory">
                  Tồn kho · {d.lowStock} sắp hết, {d.outOfStock} hết hàng
                </Link>
              </div>
            </div>
          </>
        )}
      </Load>
    </>
  );
}
function Listing({ group: g }) {
  const url = "/admin/" + g,
    { run, refresh, busy } = useStore();
  const [query, set] = useState(""),
    [page, jump] = useState(0),
    [item, edit] = useState(null);
  const list = useData(
    url + (g === "categories" ? "" : "?page=" + page + "&" + query),
  );
  const summary = useData(
    g === "inventory"
      ? url + "/summary"
      : g === "orders"
        ? url + "/counts"
        : null,
  );
  function done() {
    edit(null);
    jump(0);
    list.retry();
    summary.retry();
    refresh();
  }
  function remove(x) {
    if (confirm("Xóa hoặc ngừng sử dụng “" + (x.title || x.name) + "”?"))
      run(async () => {
        const d = await api(url + "/" + x.id, "DELETE");
        done();
        alert(
          d?.deleted === false
            ? "Đã ngừng sử dụng vì có dữ liệu liên quan."
            : "Đã xóa.",
        );
      });
  }
  if (item && g === "users")
    return (
      <div className="panel">
        <h2>{item.fullName || item.email}</h2>
        {item.email} · {item.phone} · {item.orderCount} đơn hàng
        <div className="row">
          <button
            disabled={busy}
            onClick={() => {
              if (confirm("Đổi trạng thái tài khoản này?"))
                run(async () => {
                  await api(url + "/" + item.id + "/status", "PATCH", {
                    active: !item.active,
                  });
                  done();
                }, "Đã cập nhật tài khoản");
            }}
          >
            {item.active ? "Khóa" : "Mở khóa"}
          </button>
          <button className="plain" onClick={() => edit(null)}>
            Quay lại
          </button>
        </div>
      </div>
    );
  if (item)
    return (
      <Editor group={g} item={item} done={done} close={() => edit(null)} />
    );
  const canAdd = columns[g] && g !== "inventory";
  return (
    <>
      {summary.data && (
        <p>
          {g === "inventory"
            ? summary.data.totalTitles +
              " đầu sách · " +
              summary.data.totalUnits +
              " cuốn · " +
              summary.data.lowStock +
              " sắp hết · " +
              summary.data.outOfStock +
              " hết hàng"
            : summary.data.total + " đơn hàng"}
        </p>
      )}
      <div className="row spread">
        {filters[g] && (
          <form
            className="filters"
            onSubmit={(e) => {
              const body = form(e);
              set(
                new URLSearchParams(
                  Object.entries(body).filter(([, v]) => v),
                ).toString(),
              );
              jump(0);
            }}
          >
            <Field label="Tìm kiếm" name="q" optional />
            <Field
              label="Trạng thái"
              name={filters[g][0]}
              options={{ "": "Tất cả", ...filters[g][1] }}
              optional
            />
            <button>Tìm</button>
          </form>
        )}
        {canAdd && <button onClick={() => edit({})}>Thêm mới</button>}
      </div>
      <Load state={list}>
        {(d) => (
          <>
            <div className="table">
              <table>
                <thead>
                  <tr>
                    <th>{groups[g]}</th>
                    <th>Thông tin</th>
                    <th>Trạng thái</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody>
                  {(d.content || d).map((x) => (
                    <tr key={x.id}>
                      <td>
                        {x.title || x.name || x.email || x.code}
                        <small>
                          {x.author ||
                            x.fullName ||
                            x.recipientName ||
                            x.slug ||
                            (x.name && x.code)}
                        </small>
                      </td>
                      <td>
                        {
                          {
                            books: money(x.price),
                            categories: x.bookCount + " sách",
                            inventory: x.stock + " cuốn",
                            orders: money(x.total),
                            users: x.role,
                            promotions: x.usedCount + " lượt dùng",
                          }[g]
                        }
                      </td>
                      <td>
                        {levels[x.level] ||
                          bookStatus[x.status] ||
                          statuses[x.status] ||
                          states[x.state] ||
                          active[x.active]}
                      </td>
                      <td>
                        <div className="row">
                          {g === "orders" ? (
                            <Link to={url + "/" + x.id}>Xem đơn</Link>
                          ) : (
                            <button
                              className="plain"
                              onClick={() =>
                                g === "users"
                                  ? run(async () =>
                                      edit(await api(url + "/" + x.id)),
                                    )
                                  : edit(x)
                              }
                            >
                              {g === "users" ? "Chi tiết" : "Chỉnh sửa"}
                            </button>
                          )}
                          {canAdd && (
                            <button
                              className="danger plain"
                              onClick={() => remove(x)}
                            >
                              Xóa
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {!(d.content || d).length && <p>Không có kết quả.</p>}
            <Pager data={d} change={jump} />
          </>
        )}
      </Load>
    </>
  );
}
export default function Admin() {
  const { group = "statistics" } = useParams();
  if (!Object.hasOwn(groups, group)) return <Navigate to="/admin/statistics" />;
  return (
    <>
      <h1>Quản trị nhà sách</h1>
      <nav className="tabs">
        {Object.entries(groups).map(([k, v]) => (
          <NavLink key={k} to={"/admin/" + k}>
            {v}
          </NavLink>
        ))}
      </nav>
      {group === "statistics" ? (
        <Report />
      ) : (
        <Listing key={group} group={group} />
      )}
    </>
  );
}
