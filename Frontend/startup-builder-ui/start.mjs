// Start the generated Next.js standalone server on port 3001 locally.
// Docker Compose sets PORT=3000 inside the container and maps host port 3001 to it.
process.env.PORT ??= "3001";
await import("./.next/standalone/server.js");
