// register-data.model.ts
export interface RegisterData {
  nomComplet: string;
  email: string;
  motDePass: string;
  confirmMotDePass?: string;
}

export interface RegisterStep {
  currentStep: number;
  totalSteps: number;
  data: RegisterData;
  userId?: string;
  documentUploaded?: boolean;
  profileImageUploaded?: boolean;
}