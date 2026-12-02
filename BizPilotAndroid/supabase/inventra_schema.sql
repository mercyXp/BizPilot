-- =====================================================
-- Inventra Android - Extended Supabase Schema
-- Compatible with the core 10-table schema + extended modules
-- Currency default: ZMW (Zambian Kwacha)
-- =====================================================

-- Note: Core tables (organizations, organization_members, branches, warehouses,
-- products, stock_balances, stock_movements, customers, sales, sale_items)
-- remain 100% compatible with the initial schema.

create table if not exists public.sections (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  name text not null,
  description text,
  created_at timestamptz not null default now()
);

create table if not exists public.shifts (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  branch_id uuid references public.branches(id),
  warehouse_id uuid references public.warehouses(id),
  cashier_name text not null,
  status text not null default 'open' check (status in ('open', 'closed')),
  opening_float numeric(19,4) not null default 0,
  cash_sales_total numeric(19,4) not null default 0,
  expected_cash numeric(19,4) not null default 0,
  closing_counted_cash numeric(19,4),
  variance numeric(19,4),
  opened_at timestamptz not null default now(),
  closed_at timestamptz
);

create table if not exists public.suppliers (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  code text not null,
  name text not null,
  phone text,
  email text,
  payment_terms_days int not null default 30,
  balance_owed numeric(19,4) not null default 0,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.expenses (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  branch_id uuid references public.branches(id),
  document_number text not null,
  vendor_name text not null,
  category text not null,
  amount numeric(19,4) not null,
  payment_method text not null default 'cash',
  status text not null default 'approved',
  incurred_on timestamptz not null default now(),
  created_at timestamptz not null default now()
);

create table if not exists public.employees (
  id uuid primary key default gen_random_uuid(),
  organization_id uuid not null references public.organizations(id) on delete cascade,
  branch_id uuid references public.branches(id),
  employee_number text not null,
  full_name text not null,
  email text,
  phone text,
  role_code text not null default 'cashier',
  job_title text not null default 'Store Assistant',
  base_salary numeric(19,4) not null default 0,
  status text not null default 'active',
  created_at timestamptz not null default now()
);
