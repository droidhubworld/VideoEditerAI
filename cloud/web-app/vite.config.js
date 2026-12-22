import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

const here = path.dirname(fileURLToPath(import.meta.url));

// Cloud project (cloud/web-app) ke andar ho to build seedha server ke resources me jata hai; server wahin se serve karta hai.
// Kahin aur (jaise Desktop par copy) ho to aam `dist` folder me.
const cloudResources = path.resolve(here, "../src/main/resources");
const outDir = fs.existsSync(cloudResources) ? path.join(cloudResources, "web") : "dist";

// Wireframe ki tasveerein (1 GB+) `public` me nahi hain, isliye build me kabhi nahi jatin.
// Sirf dev server (npm run dev) unhe `wireframe-assets/` se dikhata hai.
function devWireframeImages() {
  const root = path.join(here, "wireframe-assets");
  return {
    name: "dev-wireframe-images",
    apply: "serve",
    configureServer(server) {
      for (const dir of ["wireframe-images", "mobile-wireframe-images"]) {
        const base = path.join(root, dir);
        server.middlewares.use(`/${dir}`, (req, res) => {
          let file = null;
          try { file = path.join(base, path.basename(decodeURIComponent(req.url.split("?")[0]))); } catch { /* galat URL */ }
          if (!file || !file.endsWith(".png") || !fs.existsSync(file)) { res.statusCode = 404; res.end(); return; }
          res.setHeader("Content-Type", "image/png");
          fs.createReadStream(file).pipe(res);
        });
      }
    },
  };
}

// Dev me (npm run dev) /api aur /v1 cloud server (8090) par jate hain.
export default defineConfig({
  plugins: [react(), devWireframeImages()],
  build: { outDir, emptyOutDir: true },
  server: {
    host: "0.0.0.0",
    port: 3000,
    allowedHosts: true,
    // changeOrigin: false => Host header wahi rehta hai jo browser ne bheja, warna server "Origin" se mel na dekh kar
    // login/signup ko "badRequest" kar deta hai (cross-site se bachav).
    proxy: {
      "/api": { target: "http://localhost:8090", changeOrigin: false },
      "/v1": { target: "http://localhost:8090", changeOrigin: false },
    },
  },
});
