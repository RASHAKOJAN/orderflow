const formatTime = (iso) => new Date(iso).toLocaleTimeString()

export default function OrderTable({ orders }) {
  if (orders.length === 0) {
    return <p className="empty">No orders yet.</p>
  }

  return (
    <div className="card table-wrap">
      <table>
        <thead>
          <tr>
            <th>Time</th>
            <th>Product</th>
            <th>Qty</th>
            <th>Total</th>
            <th>Status</th>
            <th>Note</th>
          </tr>
        </thead>
        <tbody>
          {orders.map((order) => (
            <tr key={order.id}>
              <td className="muted">{formatTime(order.createdAt)}</td>
              <td>{order.productSku}</td>
              <td>{order.quantity}</td>
              <td>{Number(order.totalPrice).toFixed(2)}</td>
              <td>
                <span className={`pill ${order.status.toLowerCase()}`}>{order.status}</span>
              </td>
              <td className="muted">{order.rejectionReason ?? ''}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
