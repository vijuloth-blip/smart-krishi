export interface User {
    id?: number;
    fullName: string;
    email: string;
    phone: string;
    role: 'FARMER' | 'ADMIN';
    village?: string;
    district?: string;
    state?: string;
    active?: boolean;
}

export interface Farm {
    id?: number;
    farmName: string;
    location: string;
    district?: string;
    state?: string;
    totalAreaAcres: number;
    soilType: string;
    irrigationType: string;
}

export interface CropRecord {
    id?: number;
    farmId: number;
    farmName?: string;
    cropName: string;
    variety?: string;
    season: 'Kharif' | 'Rabi' | 'Zaid';
    sowingDate: string;
    expectedHarvestDate?: string;
    cultivatedAreaAcres: number;
    status: 'GROWING' | 'HARVESTED' | 'SOLD';
    totalExpense?: number;
    totalIncome?: number;
    profitLoss?: number;
}

export interface Expense {
    id?: number;
    cropRecordId: number;
    categoryId: number;
    title: string;
    amount: number;
    expenseDate: string;
    paymentMode: string;
    notes?: string;
}

export interface CropSale {
    id?: number;
    cropRecordId: number;
    saleDate: string;
    quantity: number;
    unit: string;
    pricePerUnit: number;
    totalAmount?: number;
    buyerOrMandi: string;
    notes?: string;
}
