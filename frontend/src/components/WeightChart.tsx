import { useTranslation } from 'react-i18next';
import type { Language, WeightEntryDto } from '../api/types';
import { formatDate, formatNumber } from '../utils/format';

interface Props {
  entries: WeightEntryDto[];
  language: Language;
}

export function WeightChart({ entries, language }: Props) {
  const { t } = useTranslation();
  if (entries.length === 0) {
    return <p>{t('app.empty')}</p>;
  }

  const width = 320;
  const height = 160;
  const padX = 36;
  const padY = 20;
  const plotW = width - padX * 2;
  const plotH = height - padY * 2;

  const weights = entries.map((e) => e.kg);
  const minW = Math.min(...weights);
  const maxW = Math.max(...weights);
  const range = maxW - minW || 10;

  const points = entries.map((entry, idx) => {
    const x =
      entries.length === 1 ? padX + plotW / 2 : padX + (idx / (entries.length - 1)) * plotW;
    const y = padY + plotH - ((entry.kg - minW) / range) * plotH;
    return { x, y, entry };
  });

  const polyline = points.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' ');

  return (
    <svg
      viewBox={`0 0 ${width} ${height}`}
      role="img"
      aria-label={t('animals.weightHistory')}
      style={{ width: '100%', maxWidth: '480px', height: 'auto', display: 'block' }}
    >
      <line x1={padX} y1={padY + plotH} x2={padX + plotW} y2={padY + plotH} stroke="#ccd7cf" />
      <line x1={padX} y1={padY} x2={padX} y2={padY + plotH} stroke="#ccd7cf" />
      <text x={4} y={padY + 6} fontSize="10" fill="#46574c">
        {formatNumber(maxW, language, 1)}
      </text>
      <text x={4} y={padY + plotH} fontSize="10" fill="#46574c">
        {formatNumber(minW, language, 1)}
      </text>
      {points.length > 1 && (
        <polyline fill="none" stroke="#1b6b3a" strokeWidth="2.5" points={polyline} />
      )}
      {points.map((p, i) => (
        <g key={`${p.entry.date}-${i}`}>
          <circle cx={p.x} cy={p.y} r="4.5" fill="#1b6b3a" />
          <title>
            {formatDate(p.entry.date, language)}: {formatNumber(p.entry.kg, language, 1)} kg
          </title>
        </g>
      ))}
    </svg>
  );
}
