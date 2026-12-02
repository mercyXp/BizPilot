import type { Metadata } from "next";
import Link from "next/link";
import { CheckCircle2, Download, ShieldCheck, Smartphone, WifiOff } from "lucide-react";

import { SiteFooter } from "@/components/marketing/SiteFooter";
import { SiteHeader } from "@/components/marketing/SiteHeader";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";

export const metadata: Metadata = {
  title: "Download Android App · Inventra",
  description: "Download the Inventra Android POS & Business Management APK (ZMW, online + offline-first).",
};

const APK_PATH = "/downloads/Inventra-v1.0.0.apk";

export default function DownloadPage() {
  return (
    <div className="flex min-h-screen flex-col bg-canvas text-ink">
      <SiteHeader active="solutions" />

      <main className="mx-auto w-full max-w-4xl flex-1 px-6 py-16">
        <span className="inline-flex items-center gap-2 rounded-full bg-brand-soft px-4 py-1.5 text-xs font-semibold text-brand-deep">
          <Smartphone className="h-3.5 w-3.5" />
          ANDROID POS & BUSINESS APP
        </span>

        <h1 className="mt-5 text-4xl font-bold tracking-tight text-ink sm:text-5xl">
          Download Inventra for Android
        </h1>
        <p className="mt-4 max-w-2xl text-base leading-relaxed text-secondary">
          Run your till, manage stock levels, record expenses, view double-entry accounting, and get
          AI-powered ZMW business insights on any Android phone or tablet — online or offline.
        </p>

        <Card className="mt-8 border-2 border-brand/25 bg-surface p-6 shadow-card sm:p-8">
          <div className="flex flex-col gap-6 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-brand-deep">
                Direct APK Installer
              </p>
              <h2 className="mt-1 text-2xl font-bold text-ink">Inventra v1.0.0</h2>
              <p className="mt-1 text-sm text-secondary">
                Package: <code className="rounded bg-canvas px-1.5 py-0.5 text-xs">com.inventra.android</code> · Android 8.0+ (API 26) · Currency: ZMW
              </p>
            </div>
            <a
              href={APK_PATH}
              download="Inventra-v1.0.0.apk"
              className="inline-flex items-center justify-center gap-2 rounded-full bg-brand px-6 py-3.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-deep focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brand focus-visible:ring-offset-2"
            >
              <Download className="h-4 w-4" />
              Download APK
            </a>
          </div>

          <div className="mt-6 grid gap-3 border-t border-border pt-6 sm:grid-cols-3">
            <div className="flex items-start gap-2.5 text-sm text-secondary">
              <WifiOff className="mt-0.5 h-4 w-4 shrink-0 text-brand" />
              <span>Works offline with automatic Supabase cloud sync when reconnected.</span>
            </div>
            <div className="flex items-start gap-2.5 text-sm text-secondary">
              <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-brand" />
              <span>POS checkout, barcode lookup, shifts, returns, inventory & PDF/CSV reports.</span>
            </div>
            <div className="flex items-start gap-2.5 text-sm text-secondary">
              <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-brand" />
              <span>Includes offline Demo Store mode so you can start testing immediately.</span>
            </div>
          </div>
        </Card>

        <div className="mt-10 grid gap-4 sm:grid-cols-3">
          {[
            {
              step: "01",
              title: "Download the APK",
              body: "Tap Download APK above on your Android device (or transfer Inventra-v1.0.0.apk over USB).",
            },
            {
              step: "02",
              title: "Allow Install Unknown Apps",
              body: "When prompted by Android, tap Settings and enable Allow from this source for your browser or Files app.",
            },
            {
              step: "03",
              title: "Open Inventra",
              body: "Sign in with your Supabase account or tap Open Offline / Demo Store (ZMW) to start selling.",
            },
          ].map((item) => (
            <Card key={item.step} className="p-5">
              <p className="text-xs font-bold text-brand">{item.step}</p>
              <h3 className="mt-2 text-base font-semibold text-ink">{item.title}</h3>
              <p className="mt-1.5 text-sm text-secondary">{item.body}</p>
            </Card>
          ))}
        </div>

        <div className="mt-10 flex flex-wrap items-center gap-3">
          <Button href="/demo" variant="outline">
            Try Web Demo
          </Button>
          <Link href="/" className="text-sm font-medium text-brand hover:underline">
            ← Back to Inventra Home
          </Link>
        </div>
      </main>

      <SiteFooter />
    </div>
  );
}
