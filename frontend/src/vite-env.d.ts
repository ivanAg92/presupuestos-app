/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_USUARIOS_URL: string
  readonly VITE_PRESUPUESTOS_URL: string
  readonly VITE_TRANSACCIONES_URL: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
