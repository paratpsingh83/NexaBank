/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        display: ['"Playfair Display"', 'serif'],
        body:    ['"DM Sans"', 'sans-serif'],
        mono:    ['"DM Mono"', 'monospace'],
      },
      colors: {
        navy:  { 50:'#eef2ff',100:'#e0e7ff',200:'#c7d2fe',300:'#a5b4fc',400:'#818cf8',500:'#6366f1',600:'#0f1f5c',700:'#0a1545',800:'#070f30',900:'#040920' },
        gold:  { 50:'#fffbeb',100:'#fef3c7',200:'#fde68a',300:'#fcd34d',400:'#fbbf24',500:'#c9943a',600:'#b7791f',700:'#92400e' },
        slate: { 50:'#f8fafc',100:'#f1f5f9',200:'#e2e8f0',300:'#cbd5e1',400:'#94a3b8',500:'#64748b',600:'#475569',700:'#334155',800:'#1e293b',900:'#0f172a' },
      },
      boxShadow: {
        'card':    '0 1px 3px rgba(0,0,0,.06), 0 4px 16px rgba(0,0,0,.04)',
        'card-lg': '0 4px 6px rgba(0,0,0,.05), 0 10px 40px rgba(0,0,0,.08)',
        'glow':    '0 0 0 3px rgba(99,102,241,0.15)',
      },
      animation: {
        'fade-in':    'fadeIn .35s ease forwards',
        'slide-up':   'slideUp .4s cubic-bezier(.16,1,.3,1) forwards',
        'slide-right':'slideRight .4s cubic-bezier(.16,1,.3,1) forwards',
        'count-up':   'countUp .6s ease forwards',
      },
      keyframes: {
        fadeIn:    { from:{ opacity:'0' }, to:{ opacity:'1' } },
        slideUp:   { from:{ opacity:'0', transform:'translateY(16px)' }, to:{ opacity:'1', transform:'translateY(0)' } },
        slideRight:{ from:{ opacity:'0', transform:'translateX(-16px)' }, to:{ opacity:'1', transform:'translateX(0)' } },
      },
    },
  },
  plugins: [],
}
