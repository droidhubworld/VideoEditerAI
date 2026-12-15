import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Build seedha cloud server ke resources me jata hai; server wahin se serve karta hai.
// Dev me (npm run dev) /api aur /v1 cloud server (8090) par jate hain.
export default defineConfig({
  plugins: [react()],
  build: { outDir: "../src/main/resources/web", emptyOutDir: true },
  // changeOrigin: false => Host header wahi rehta hai jo browser ne bheja (localhost:5173), warna server "Origin" se mel na dekh kar
  // login/signup ko "badRequest" kar deta hai (cross-site se bachav).
  server: { proxy: {
    "/api": { target: "http://localhost:8090", changeOrigin: false },
    "/v1": { target: "http://localhost:8090", changeOrigin: false },
  } },
});
