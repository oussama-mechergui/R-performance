// user.model.ts
export interface User {
  id?: string;
  nomComplet: string;
  email: string;
  motDePass: string;
  active: boolean;
  verifie: boolean;
  imageUrl?: string;
  imagePublicId?: string; // Added for Cloudinary
  
  // Document fields
  documentUrl?: string;
  documentName?: string;
  documentVerified?: boolean;
  documentUploadDate?: string;
}