export type Role = 'ADMIN' | 'STAFF';

export interface User {
  id: number;
  username: string;
  fullName: string;
  role: Role;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInMs: number;
  user: User;
}

export interface BootstrapStatus {
  adminExists: boolean;
  envConfigured: boolean;
}

export interface Product {
  id: number;
  sku: string;
  name: string;
  category: string;
  price: number;
  stock: number;
  lowStockThreshold: number;
  lowStock: boolean;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface ProductRequest {
  sku: string;
  name: string;
  category: string;
  price: number;
  stock: number;
  lowStockThreshold: number;
}

export interface InvoiceItemRequest {
  productId: number;
  quantity: number;
}

export interface CreateInvoiceRequest {
  customerName: string;
  discountPercent: number;
  taxPercent: number;
  items: InvoiceItemRequest[];
}

export interface InvoiceItem {
  id: number;
  productId: number;
  productSku: string;
  productName: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface Invoice {
  id: number;
  invoiceNumber: string;
  customerName: string;
  createdByUsername: string;
  subtotal: number;
  discountPercent: number;
  discountAmount: number;
  taxPercent: number;
  taxAmount: number;
  totalAmount: number;
  createdAt: string;
  items: InvoiceItem[];
}

export interface DailySales {
  date: string;
  invoiceCount: number;
  revenue: number;
}

export interface TopProductSales {
  productId: number;
  sku: string;
  productName: string;
  quantitySold: number;
  revenue: number;
}

export interface SalesReport {
  fromDate: string;
  toDate: string;
  totalRevenue: number;
  totalInvoices: number;
  totalItemsSold: number;
  dailyTotals: DailySales[];
  topProducts: TopProductSales[];
}

export interface ApiErrorPayload {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}
