import { defineConfig, loadEnv } from "vite";
import uni from "@dcloudio/vite-plugin-uni";

// https://vitejs.dev/config/
export default defineConfig(({ command, mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  const apiBase = (process.env.VITE_API_BASE || env.VITE_API_BASE || "").trim();
  if (command === "build" && !apiBase) {
    throw new Error(
      "VITE_API_BASE 未配置：生产构建必须注入 API 地址，例如 VITE_API_BASE=https://api.example.com npm run build:h5"
    );
  }
  return {
    plugins: [uni()],
  };
});
