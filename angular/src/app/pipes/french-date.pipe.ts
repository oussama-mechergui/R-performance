// french-date.pipe.ts
import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'frenchDate'
})
export class FrenchDatePipe implements PipeTransform {
  
  transform(value: any, format: string = 'dd/MM/yyyy HH:mm'): string {
    if (!value) return '';
    
    // Si c'est déjà une chaîne au format français, la retourner directement
    if (typeof value === 'string' && value.match(/^\d{2}\/\d{2}\/\d{4}/)) {
      if (format === 'dd/MM/yyyy') {
        return value.substring(0, 10);
      } else if (format === 'dd/MM/yyyy HH:mm') {
        return value;
      } else if (format === 'dd MMMM yyyy') {
        // Convertir le format français en objet Date pour reformater
        const parts = value.split(' ');
        const datePart = parts[0];
        const [day, month, year] = datePart.split('/');
        const date = new Date(parseInt(year), parseInt(month) - 1, parseInt(day));
        return date.toLocaleDateString('fr-FR', { 
          day: '2-digit', 
          month: 'long', 
          year: 'numeric' 
        });
      }
      return value;
    }
    
    // Si c'est un objet Date ou une chaîne ISO, utiliser le pipe standard
    try {
      const date = new Date(value);
      if (isNaN(date.getTime())) return String(value);
      
      const day = date.getDate().toString().padStart(2, '0');
      const month = (date.getMonth() + 1).toString().padStart(2, '0');
      const year = date.getFullYear();
      const hours = date.getHours().toString().padStart(2, '0');
      const minutes = date.getMinutes().toString().padStart(2, '0');
      
      if (format === 'dd/MM/yyyy') {
        return `${day}/${month}/${year}`;
      } else if (format === 'dd MMMM yyyy') {
        return date.toLocaleDateString('fr-FR', { 
          day: '2-digit', 
          month: 'long', 
          year: 'numeric' 
        });
      } else {
        return `${day}/${month}/${year} ${hours}:${minutes}`;
      }
    } catch (e) {
      return String(value);
    }
  }
}