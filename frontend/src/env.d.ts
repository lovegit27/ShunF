/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** 生产 API 地址，如 https://api.example.com；未设置时回退 localhost:8080 */
  readonly VITE_API_BASE?: string
}

declare module '*.vue' {
  import { DefineComponent } from 'vue'
  // eslint-disable-next-line @typescript-eslint/no-explicit-any, @typescript-eslint/ban-types
  const component: DefineComponent<{}, {}, any>
  export default component
}
