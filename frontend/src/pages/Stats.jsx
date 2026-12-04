import { useEffect, useState } from 'react'
import {
  BarController, BarElement, CategoryScale, Chart as ChartJS, Legend, LinearScale,
  LineController, LineElement, PointElement, Tooltip,
} from 'chart.js'
import { Bar } from 'react-chartjs-2'
import { api } from '../api'
import { ErrorMessage, Loading } from '../components/ui'
import { MONTHS, MONTHS_LONG, fmtMinutes } from '../format'

ChartJS.register(
  BarController, LineController, CategoryScale, LinearScale, BarElement, LineElement, PointElement, Tooltip, Legend,
)

const COLORS = { tasks: '#2f6fde', worked: '#14a37f', estimated: '#b0b8c4', actual: '#e08a1e' }

function Tile({ label, value, sub }) {
  return (
    <div className="card tile">
      <div className="muted small">{label}</div>
      <div className="tile-value">{value}</div>
      {sub && <div className="muted small">{sub}</div>}
    </div>
  )
}

function Summary({ s }) {
  const diff = s.totalMinutesActual - s.totalMinutesEstimated
  return (
    <div className="tiles">
      <Tile label="Task-uri finalizate" value={s.tasksCompleted} />
      <Tile label="Timp lucrat în perioadă" value={fmtMinutes(s.totalMinutesWorked)} />
      <Tile label="Estimat (task-uri finalizate)" value={fmtMinutes(s.totalMinutesEstimated)} />
      <Tile
        label="Real (task-uri finalizate)"
        value={fmtMinutes(s.totalMinutesActual)}
        sub={s.totalMinutesEstimated > 0 ? `${diff > 0 ? '+' : diff < 0 ? '−' : ''}${fmtMinutes(Math.abs(diff))} față de estimare` : null}
      />
    </div>
  )
}

const chartOptions = {
  responsive: true,
  maintainAspectRatio: false,
  interaction: { mode: 'index', intersect: false },
  scales: {
    y: { beginAtZero: true, position: 'left', title: { display: true, text: 'Task-uri' }, ticks: { precision: 0 } },
    y1: { beginAtZero: true, position: 'right', grid: { drawOnChartArea: false }, title: { display: true, text: 'Minute' } },
  },
}

export default function Stats() {
  const now = new Date()
  const [mode, setMode] = useState('monthly')
  const [month, setMonth] = useState(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
  const [year, setYear] = useState(now.getFullYear())
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let cancelled = false
    setError(null)
    const req = mode === 'monthly'
      ? api.monthlyStats(...month.split('-').map(Number))
      : api.yearlyStats(year)
    req
      .then((data) => !cancelled && setResult({ mode, data }))
      .catch((err) => !cancelled && setError(err))
    return () => { cancelled = true }
  }, [mode, month, year])

  // Afișăm doar datele care corespund modului curent (evită o randare cu datele vechi după comutare).
  const stats = result && result.mode === mode ? result.data : null

  const downloadCsv = async () => {
    try {
      const res = await api.yearlyCsv(year)
      const url = URL.createObjectURL(await res.blob())
      const a = document.createElement('a')
      a.href = url
      a.download = `statistici-${year}.csv`
      a.click()
      URL.revokeObjectURL(url)
    } catch (err) {
      setError(err)
    }
  }

  const empty = stats && stats.tasksCompleted === 0 && stats.totalMinutesWorked === 0
  let chart = null
  if (stats && !empty) {
    const rows = mode === 'monthly' ? stats.days : stats.months
    chart = {
      labels: rows.map((r) => (mode === 'monthly' ? r.day : MONTHS[r.month - 1])),
      datasets: [
        { type: 'bar', label: 'Task-uri finalizate', data: rows.map((r) => r.tasksCompleted), backgroundColor: COLORS.tasks, yAxisID: 'y' },
        { type: 'line', label: 'Minute lucrate', data: rows.map((r) => r.minutesWorked), borderColor: COLORS.worked, backgroundColor: COLORS.worked, yAxisID: 'y1', tension: 0.3 },
      ],
    }
  }

  const years = Array.from({ length: 6 }, (_, i) => now.getFullYear() - 4 + i)

  return (
    <>
      <div className="section-head">
        <h1>Statistici</h1>
        <div className="row-inline">
          <div className="segmented">
            <button className={mode === 'monthly' ? 'active' : ''} onClick={() => setMode('monthly')}>Lunar</button>
            <button className={mode === 'yearly' ? 'active' : ''} onClick={() => setMode('yearly')}>Anual</button>
          </div>
          {mode === 'monthly' ? (
            <input type="month" value={month} onChange={(e) => e.target.value && setMonth(e.target.value)} aria-label="Luna" />
          ) : (
            <>
              <select value={year} onChange={(e) => setYear(Number(e.target.value))} aria-label="Anul">
                {years.map((y) => <option key={y} value={y}>{y}</option>)}
              </select>
              <button className="btn ghost" onClick={downloadCsv}>⬇ Export CSV</button>
            </>
          )}
        </div>
      </div>

      <ErrorMessage error={error} />
      {!stats && !error && <Loading />}
      {stats && (
        <>
          <p className="muted">
            {mode === 'monthly'
              ? `Luna ${MONTHS_LONG[stats.month - 1]} ${stats.year}`
              : `Anul ${stats.year}, defalcat pe luni`}
          </p>
          <Summary s={stats} />
          {empty ? (
            <div className="card empty">Nu există date pentru această perioadă.</div>
          ) : (
            <div className="card chart">
              <Bar data={chart} options={chartOptions} />
            </div>
          )}
          {mode === 'yearly' && (
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr><th>Luna</th><th className="num">Finalizate</th><th className="num">Lucrat</th><th className="num">Estimat</th><th className="num">Real</th></tr>
                </thead>
                <tbody>
                  {stats.months.map((m) => (
                    <tr key={m.month}>
                      <td>{MONTHS_LONG[m.month - 1]}</td>
                      <td className="num">{m.tasksCompleted}</td>
                      <td className="num">{fmtMinutes(m.minutesWorked)}</td>
                      <td className="num">{fmtMinutes(m.minutesEstimated)}</td>
                      <td className="num">{fmtMinutes(m.minutesActual)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </>
  )
}
