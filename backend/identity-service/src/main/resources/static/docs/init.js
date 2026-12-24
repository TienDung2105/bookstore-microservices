(async () => {
  const status = document.getElementById("status");
  try {
    const specs = await Promise.all(
      [
        "identity",
        "catalog",
        "cart",
        "order",
        "inventory",
        "promotion",
        "review",
      ].map(async (name) => {
        const r = await fetch("/openapi/" + name);
        if (!r.ok) throw new Error(name + " trả HTTP " + r.status);
        return r.json();
      }),
    );
    const spec = mergeBookstoreSpecs(specs);
    window.ui = SwaggerUIBundle({
      spec,
      dom_id: "#swagger-ui",
      deepLinking: true,
      filter: true,
      docExpansion: "none",
      persistAuthorization: false,
      validatorUrl: null,
    });
    status.remove();
  } catch (e) {
    status.textContent =
      "Chưa tải được tài liệu. Server có thể đang khởi động. Tải lại trang sau ít phút. " +
      e.message;
  }
})();
