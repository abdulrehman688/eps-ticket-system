/* ============================================================
   Lightweight Canvas Chart Library
   Minimal bar/line/donut chart renderers using native Canvas 2D
   (no external dependencies, per project tech-stack constraints)
   ============================================================ */

const ChartColors = {
  primary: '#00E5FF',
  secondary: '#7B61FF',
  accent: '#00FFA3',
  danger: '#FF3D71',
  warning: '#FFB800',
  muted: '#5C6491',
  grid: 'rgba(255,255,255,0.06)',
  text: '#9BA3C7'
};

function setupCanvas(canvas) {
  const dpr = window.devicePixelRatio || 1;
  const rect = canvas.getBoundingClientRect();
  canvas.width = rect.width * dpr;
  canvas.height = (rect.height || 260) * dpr;
  const ctx = canvas.getContext('2d');
  ctx.scale(dpr, dpr);
  return { ctx, width: rect.width, height: rect.height || 260 };
}

/**
 * Grouped bar chart. data = [{ label, values: [{value, color}] }]
 */
function drawGroupedBarChart(canvas, data, options = {}) {
  const { ctx, width, height } = setupCanvas(canvas);
  const padding = { top: 30, right: 20, bottom: 40, left: 50 };
  const chartW = width - padding.left - padding.right;
  const chartH = height - padding.top - padding.bottom;

  const maxVal = options.maxValue || Math.max(...data.flatMap(d => d.values.map(v => v.value))) * 1.15;

  // Grid lines
  ctx.strokeStyle = ChartColors.grid;
  ctx.lineWidth = 1;
  ctx.font = '11px Inter, sans-serif';
  ctx.fillStyle = ChartColors.text;
  const gridLines = 5;
  for (let i = 0; i <= gridLines; i++) {
    const y = padding.top + (chartH / gridLines) * i;
    ctx.beginPath();
    ctx.moveTo(padding.left, y);
    ctx.lineTo(width - padding.right, y);
    ctx.stroke();
    const val = maxVal - (maxVal / gridLines) * i;
    ctx.fillText(val.toFixed(0), 8, y + 4);
  }

  const groupWidth = chartW / data.length;
  const barCount = data[0]?.values.length || 1;
  const barWidth = Math.min(36, (groupWidth * 0.6) / barCount);
  const gap = 6;

  data.forEach((group, gi) => {
    const groupX = padding.left + groupWidth * gi + groupWidth / 2;
    const totalBarsWidth = barCount * barWidth + (barCount - 1) * gap;
    let x = groupX - totalBarsWidth / 2;

    group.values.forEach(v => {
      const barH = (v.value / maxVal) * chartH;
      const y = padding.top + chartH - barH;

      const gradient = ctx.createLinearGradient(0, y, 0, y + barH);
      gradient.addColorStop(0, v.color);
      gradient.addColorStop(1, v.color + '55');

      ctx.fillStyle = gradient;
      roundRect(ctx, x, y, barWidth, barH, 4);
      ctx.fill();

      // Value label
      ctx.fillStyle = ChartColors.text;
      ctx.font = '11px Space Grotesk, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(v.value.toFixed(1), x + barWidth / 2, y - 6);

      x += barWidth + gap;
    });

    // Group label
    ctx.fillStyle = ChartColors.text;
    ctx.font = '12px Inter, sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(group.label, groupX, height - padding.bottom + 20);
  });
  ctx.textAlign = 'left';
}

/**
 * Donut chart. data = [{ label, value, color }]
 */
function drawDonutChart(canvas, data, options = {}) {
  const { ctx, width, height } = setupCanvas(canvas);
  const cx = width / 2;
  const cy = height / 2 - 10;
  const radius = Math.min(width, height) / 2 - 30;
  const innerRadius = radius * 0.6;

  const total = data.reduce((sum, d) => sum + d.value, 0) || 1;
  let startAngle = -Math.PI / 2;

  data.forEach(d => {
    const sliceAngle = (d.value / total) * Math.PI * 2;
    ctx.beginPath();
    ctx.arc(cx, cy, radius, startAngle, startAngle + sliceAngle);
    ctx.arc(cx, cy, innerRadius, startAngle + sliceAngle, startAngle, true);
    ctx.closePath();
    ctx.fillStyle = d.color;
    ctx.fill();
    startAngle += sliceAngle;
  });

  // Center label
  ctx.fillStyle = ChartColors.text;
  ctx.font = '12px Inter, sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText('Total', cx, cy - 4);
  ctx.font = 'bold 18px Space Grotesk, sans-serif';
  ctx.fillStyle = '#F5F7FF';
  ctx.fillText(total.toString(), cx, cy + 16);
  ctx.textAlign = 'left';
}

/**
 * Horizontal progress comparison chart. data = [{ label, mqaps, ehps, unit }]
 */
function drawComparisonChart(canvas, data) {
  const { ctx, width, height } = setupCanvas(canvas);
  const padding = { top: 20, right: 60, bottom: 20, left: 110 };
  const rowHeight = (height - padding.top - padding.bottom) / data.length;

  data.forEach((d, i) => {
    const y = padding.top + rowHeight * i + rowHeight / 2;
    const maxVal = Math.max(d.mqaps, d.ehps) * 1.1;
    const barAreaWidth = width - padding.left - padding.right;

    // Label
    ctx.fillStyle = ChartColors.text;
    ctx.font = '12px Inter, sans-serif';
    ctx.textAlign = 'right';
    ctx.fillText(d.label, padding.left - 12, y + 4);
    ctx.textAlign = 'left';

    // MQAPS bar
    const mqapsW = (d.mqaps / maxVal) * barAreaWidth;
    ctx.fillStyle = ChartColors.muted;
    roundRect(ctx, padding.left, y - 14, mqapsW, 10, 3);
    ctx.fill();
    ctx.fillStyle = ChartColors.text;
    ctx.font = '10px Inter, sans-serif';
    ctx.fillText(`${d.mqaps}${d.unit || ''}`, padding.left + mqapsW + 6, y - 6);

    // EHPS bar
    const ehpsW = (d.ehps / maxVal) * barAreaWidth;
    const gradient = ctx.createLinearGradient(padding.left, 0, padding.left + ehpsW, 0);
    gradient.addColorStop(0, ChartColors.accent);
    gradient.addColorStop(1, ChartColors.primary);
    ctx.fillStyle = gradient;
    roundRect(ctx, padding.left, y + 4, ehpsW, 10, 3);
    ctx.fill();
    ctx.fillStyle = ChartColors.accent;
    ctx.font = 'bold 10px Space Grotesk, sans-serif';
    ctx.fillText(`${d.ehps}${d.unit || ''}`, padding.left + ehpsW + 6, y + 12);
  });
}

function roundRect(ctx, x, y, w, h, r) {
  if (w <= 0) w = 0.01;
  if (h <= 0) h = 0.01;
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}
