import type { Metadata } from "next";
import { GeistSans } from "geist/font/sans";
import { headers } from "next/headers";
import { AppProviders } from "@/components/providers/app-providers";
import "./globals.css";

export const metadata: Metadata = {
  title: {
    default: "GoUp Comandas",
    template: "%s | GoUp Comandas",
  },
  description: "Gestão simples e rápida para seu estabelecimento.",
};

export default async function RootLayout({ children }: LayoutProps<"/">) {
  await headers();
  return (
    <html lang="pt-BR" className={GeistSans.variable}>
      <body>
        <AppProviders>{children}</AppProviders>
      </body>
    </html>
  );
}
