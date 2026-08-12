export default function InventoryPanel({ items }) {
  if (items.length === 0) {
    return <p className="empty">Inventory service unreachable.</p>
  }

  const max = Math.max(...items.map((item) => item.availableQuantity), 1)

  return (
    <div className="card">
      {items.map((item) => (
        <div key={item.sku} className="stock-row">
          <span className="stock-sku">{item.sku}</span>
          <span className="stock-bar">
            <span
              className={item.availableQuantity === 0 ? 'stock-fill empty-stock' : 'stock-fill'}
              style={{ width: `${(item.availableQuantity / max) * 100}%` }}
            />
          </span>
          <span className="stock-count">{item.availableQuantity}</span>
        </div>
      ))}
    </div>
  )
}
