import { defineConfig } from "vite";
export default defineConfig({
  esbuild: { jsx: "automatic" },
  server: {
    proxy: {
      "/docs": process.env.GATEWAY_URL || "http://127.0.0.1:8080",
      "/swagger-ui": process.env.GATEWAY_URL || "http://127.0.0.1:8080",
      "/openapi": process.env.GATEWAY_URL || "http://127.0.0.1:8080",
      "/api/v1": process.env.GATEWAY_URL || "http://127.0.0.1:8080",
    },
  },
});
