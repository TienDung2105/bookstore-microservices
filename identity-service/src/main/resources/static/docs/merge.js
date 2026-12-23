/* Fully qualified schema names prevent collisions between service DTOs. */
function mergeBookstoreSpecs(specs) {
  const merged = {
    openapi: "3.0.1",
    info: {
      title: "API Nhà sách · Identity và Commerce",
      version: "v1",
      description:
        "Toàn bộ API công khai của hai service. Chọn Try it out để thử. Đăng nhập tại POST /api/v1/auth/login, copy data.accessToken vào Authorize. API quản trị yêu cầu ADMIN. Thao tác ghi sẽ thay đổi dữ liệu thật.",
    },
    servers: [{ url: location.origin }],
    paths: {},
    components: {},
    tags: [],
  };
  for (const spec of specs) {
    for (const [path, item] of Object.entries(spec.paths)) {
      if (merged.paths[path]) {
        if (path === "/api/v1/health") continue;
        throw new Error("Trùng đường dẫn " + path);
      }
      merged.paths[path] = item;
    }
    for (const [kind, entries] of Object.entries(spec.components || {})) {
      merged.components[kind] ??= {};
      for (const [key, value] of Object.entries(entries)) {
        const old = merged.components[kind][key];
        if (old && JSON.stringify(old) !== JSON.stringify(value))
          throw new Error("Schema trùng tên " + key);
        merged.components[kind][key] = value;
      }
    }
  }
  return merged;
}
