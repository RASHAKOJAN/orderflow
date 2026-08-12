const STATUSES = ['PENDING', 'CONFIRMED', 'REJECTED']

export default function StatusSummary({ orders }) {
  const counts = STATUSES.map((status) => ({
    status,
    count: orders.filter((order) => order.status === status).length,
  }))

  return (
    <div className="summary">
      {counts.map(({ status, count }) => (
        <div key={status} className={`tile ${status.toLowerCase()}`}>
          <span className="tile-count">{count}</span>
          <span className="tile-label">{status}</span>
        </div>
      ))}
    </div>
  )
}
