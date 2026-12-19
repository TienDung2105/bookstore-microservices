import { defineConfig } from "vite";
export default defineConfig({
  esbuild: { jsx: "automatic" },
  server: {
    proxy: { "/api/v1": process.env.GATEWAY_URL || "http://127.0.0.1:8080" },
  },
});
