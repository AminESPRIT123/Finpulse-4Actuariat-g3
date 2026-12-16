import { Pipe, PipeTransform } from '@angular/core';

const formatter = new Intl.NumberFormat('fr-FR', {
  minimumFractionDigits: 0,
  maximumFractionDigits: 3,
});

/** 12150.5 → « 12 150,5 TND » */
@Pipe({ name: 'fpMoney' })
export class MoneyPipe implements PipeTransform {
  transform(value: number | null | undefined, currency = 'TND'): string {
    if (value === null || value === undefined) {
      return '—';
    }
    return `${formatter.format(Number(value))} ${currency}`.trim();
  }
}
