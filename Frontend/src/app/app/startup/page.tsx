import { redirect } from "next/navigation";

export default function StartupBuilderRedirect() {
  redirect(process.env.NEXT_PUBLIC_STARTUP_BUILDER_URL || "http://localhost:3001");
}