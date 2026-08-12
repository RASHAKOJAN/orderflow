import { useState } from 'react'

const EMPTY = { customerEmail: 'demo@orderflow.com', productSku: '', quantity: 1, totalPrice: '25.00' }

export default function OrderForm({ inventory, onSubmit }) {
  const [form, setForm] = useState(EMPTY)
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState(null)

  const sku = form.productSku || inventory[0]?.sku || ''

  const update = (field) => (event) => setForm({ ...form, [field]: event.target.value })

  const handleSubmit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setFailure(null)
    try {
      await onSubmit({
        customerEmail: form.customerEmail,
        productSku: sku,
        quantity: Number(form.quantity),
        totalPrice: Number(form.totalPrice),
      })
      setForm({ ...EMPTY, customerEmail: form.customerEmail })
    } catch (cause) {
      setFailure(cause.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="card">
      <label>
        Email
        <input type="email" value={form.customerEmail} onChange={update('customerEmail')} required />
      </label>

      <label>
        Product
        <select value={sku} onChange={update('productSku')}>
          {inventory.map((item) => (
            <option key={item.sku} value={item.sku}>
              {item.sku} ({item.availableQuantity} in stock)
            </option>
          ))}
        </select>
      </label>

      <div className="row">
        <label>
          Quantity
          <input type="number" min="1" value={form.quantity} onChange={update('quantity')} required />
        </label>
        <label>
          Total price
          <input type="number" step="0.01" min="0.01" value={form.totalPrice} onChange={update('totalPrice')} required />
        </label>
      </div>

      <button type="submit" disabled={busy || inventory.length === 0}>
        {busy ? 'Placing…' : 'Place order'}
      </button>

      <p className="hint">
        Order more than the stock on hand to see a rejection.
      </p>

      {failure && <p className="error">{failure}</p>}
    </form>
  )
}
