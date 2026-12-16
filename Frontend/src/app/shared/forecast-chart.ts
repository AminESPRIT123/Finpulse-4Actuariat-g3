import { Component, computed, input } from '@angular/core';
import { ForecastPoint } from '../features/tresorerie/tresorerie.api';

const W = 640;
const H = 220;
const PAD = { top: 16, right: 16, bottom: 28, left: 64 };

/** Courbe du solde prévisionnel (SVG, sans dépendance) avec le seuil minimal en pointillés. */
@Component({
  selector: 'fp-forecast-chart',
  template: `
    @if (geometry(); as g) {
      <svg [attr.viewBox]="'0 0 ' + width + ' ' + height" role="img"
           [attr.aria-label]="'Solde prévisionnel sur ' + (points().length - 1) + ' jours'">
        <defs>
          <linearGradient id="fp-area" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="#7c3aed" stop-opacity="0.22" />
            <stop offset="100%" stop-color="#7c3aed" stop-opacity="0" />
          </linearGradient>
        </defs>
        @for (t of g.ticks; track t.y) {
          <line [attr.x1]="pad.left" [attr.x2]="width - pad.right" [attr.y1]="t.y" [attr.y2]="t.y" class="grid" />
          <text [attr.x]="pad.left - 8" [attr.y]="t.y + 4" text-anchor="end" class="axis">{{ t.label }}</text>
        }
        @for (x of g.xLabels; track x.x) {
          <text [attr.x]="x.x" [attr.y]="height - 8" text-anchor="middle" class="axis">{{ x.label }}</text>
        }
        @if (g.thresholdY !== null) {
          <line [attr.x1]="pad.left" [attr.x2]="width - pad.right" [attr.y1]="g.thresholdY" [attr.y2]="g.thresholdY" class="threshold" />
          <text [attr.x]="width - pad.right" [attr.y]="g.thresholdY - 6" text-anchor="end" class="threshold-label">Seuil minimal</text>
        }
        <path [attr.d]="g.area" fill="url(#fp-area)" />
        <path [attr.d]="g.line" class="line" />
        @for (m of g.below; track m.x) {
          <circle [attr.cx]="m.x" [attr.cy]="m.y" r="3.5" class="below" />
        }
      </svg>
    }
  `,
  styles: `
    :host { display: block; }
    svg { width: 100%; height: auto; display: block; }
    .grid { stroke: #efeaf8; }
    .axis { font-size: 11px; fill: #6b6180; }
    .line { fill: none; stroke: #6d28d9; stroke-width: 2.5; stroke-linejoin: round; }
    .threshold { stroke: #db2777; stroke-dasharray: 6 5; stroke-width: 1.5; }
    .threshold-label { font-size: 11px; fill: #db2777; font-weight: 600; }
    .below { fill: #dc2626; }
  `,
})
export class ForecastChart {
  readonly points = input.required<ForecastPoint[]>();
  readonly threshold = input<number | null>(null);

  protected readonly width = W;
  protected readonly height = H;
  protected readonly pad = PAD;

  protected readonly geometry = computed(() => {
    const pts = this.points();
    if (pts.length < 2) {
      return null;
    }
    const threshold = this.threshold();
    const values = pts.map((p) => p.balance);
    if (threshold !== null) {
      values.push(threshold);
    }
    let min = Math.min(...values);
    let max = Math.max(...values);
    if (min === max) {
      min -= 1;
      max += 1;
    }
    const span = max - min;
    min -= span * 0.08;
    max += span * 0.08;

    const innerW = W - PAD.left - PAD.right;
    const innerH = H - PAD.top - PAD.bottom;
    const x = (i: number) => PAD.left + (i / (pts.length - 1)) * innerW;
    const y = (v: number) => PAD.top + (1 - (v - min) / (max - min)) * innerH;

    const line = pts.map((p, i) => `${i ? 'L' : 'M'}${x(i).toFixed(1)},${y(p.balance).toFixed(1)}`).join(' ');
    const area = `${line} L${x(pts.length - 1).toFixed(1)},${PAD.top + innerH} L${PAD.left},${PAD.top + innerH} Z`;

    const ticks = [0, 1, 2, 3].map((k) => {
      const v = min + ((max - min) * k) / 3;
      return { y: y(v), label: compact(v) };
    });

    const step = Math.max(1, Math.round((pts.length - 1) / 3));
    const xLabels = pts
      .map((p, i) => ({ i, p }))
      .filter(({ i }) => i % step === 0 || i === pts.length - 1)
      .map(({ i, p }) => ({ x: x(i), label: i === 0 ? "Aujourd'hui" : `J+${i}` }))
      .filter((l, idx, arr) => idx === 0 || l.x - arr[idx - 1].x > 50);

    const below =
      threshold === null
        ? []
        : pts
            .map((p, i) => ({ p, i }))
            .filter(({ p, i }) => p.balance < threshold && (i === 0 || pts[i - 1].balance >= threshold))
            .map(({ p, i }) => ({ x: x(i), y: y(p.balance) }));

    return { line, area, ticks, xLabels, below, thresholdY: threshold === null ? null : y(threshold) };
  });
}

function compact(v: number): string {
  return new Intl.NumberFormat('fr-FR', { notation: 'compact', maximumFractionDigits: 1 }).format(v);
}
