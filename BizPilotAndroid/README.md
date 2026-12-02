# Inventra Android (Online + Offline-First POS & Business Management)

Offline-first and cloud-synced Android platform for **Inventra** — AI-powered, multi-industry business management SaaS unifying POS, inventory, sales, purchasing, accounting, employee management, and business analytics. Default currency: **ZMW (Zambian Kwacha)**.

Built with:
- **Kotlin + Jetpack Compose (Material 3)**
- **Room** (local offline-first SQLite database with atomic transactions)
- **Supabase** (Auth + Postgrest + Realtime)
- **Hilt** (dependency injection)
- **WorkManager** (automatic background sync when back online)
- **DataStore** (preferences, theme, compliance settings)

## Modules Implemented

- **Main Hub**: Home greeting & recently opened store, Multi-industry Stores manager, ZMW Subscription Plans, Account & Sync diagnostics
- **Store Workspace & Drawer**: Light/Dark theme toggle, multi-branch selector, full navigation across all business modules
- **Store Dashboard**: Monthly ZMW revenue hero card with live Sync status, Make Sale & Add Stock quick actions, KPI cards, Needs Restocking alerts
- **POS (New Sale)**: Item cards with inline Price / Qty / Discount (ZMW), Barcode lookup, Customer picker, Cash/Mobile Money/Card/Credit checkout, Digital Receipt
- **Sales & Operations**: Sales history, Sale Returns (with optional restock), Customers (search by name/phone/email/TPIN, credit limits & debt collection), Cashier Shifts (opening float, cash in/out, counted cash variance)
- **Inventory & Purchasing**: Products catalogue, Stock Levels & Adjustments, Stock Transfers & Storage Center Transfers, Storage Centers, Shop Sections, Suppliers, Purchase Orders & Goods Receiving, Purchase Returns
- **Finance, Team, Reports & AI**: Expense Tracker, Double-Entry Accounting (P&L, Chart of Accounts, Journal Ledger), Store Assistants & Staff Payroll, Exportable Reports (PDF & CSV), **Inventra AI** Assistant, ZRA Smart Invoice, Integrations & Settings

## Local Configuration

Edit `local.properties` in the `BizPilotAndroid` project root:

```properties
sdk.dir=C:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_ANON_KEY=your-anon-key
```

> Note: The app also supports **Offline / Demo Store Mode** directly from the Sign-In screen so you can test and use every feature immediately in ZMW even before configuring Supabase keys.
