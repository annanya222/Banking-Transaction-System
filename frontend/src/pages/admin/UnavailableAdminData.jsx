export default function UnavailableAdminData({ title, detail }) {
  return (
    <>
      <h2>{title}</h2>
      <div className="card">
        <p>{detail}</p>
        <p className="muted small">This screen does not show sample records or claim an operation succeeded.</p>
      </div>
    </>
  )
}
