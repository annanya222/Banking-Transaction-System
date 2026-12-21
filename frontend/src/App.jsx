import { Navigate, Route, Routes } from 'react-router-dom'
import ProtectedRoute from './ProtectedRoute'
import Login from './pages/Login'
import Signup from './pages/Signup'
import CustomerLayout from './components/CustomerLayout'
import AdminLayout from './components/AdminLayout'
import CustomerDashboard from './pages/customer/CustomerDashboard'
import CustomerAccounts from './pages/customer/CustomerAccounts'
import NewTransaction from './pages/customer/NewTransaction'
import CustomerHistory from './pages/customer/CustomerHistory'
import AdminDashboard from './pages/admin/AdminDashboard'
import AdminCustomers from './pages/admin/AdminCustomers'
import AdminAccounts from './pages/admin/AdminAccounts'
import AdminTransactions from './pages/admin/AdminTransactions'
import AdminFailureRecordings from './pages/admin/AdminFailureRecordings'
import CustomerProfile from './pages/customer/CustomerProfile'
import AdminAuditLogs from './pages/admin/AdminAuditLogs'

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/signup" element={<Signup />} />

      <Route
        path="/customer"
        element={<ProtectedRoute role="CUSTOMER"><CustomerLayout /></ProtectedRoute>}
      >
        <Route index element={<CustomerDashboard />} />
        <Route path="accounts" element={<CustomerAccounts />} />
        <Route path="transact" element={<NewTransaction />} />
        <Route path="history" element={<CustomerHistory />} />
        <Route path="profile" element={<CustomerProfile />} />
      </Route>

      <Route
        path="/admin"
        element={<ProtectedRoute role="ADMIN"><AdminLayout /></ProtectedRoute>}
      >
        <Route index element={<AdminDashboard />} />
        <Route path="customers" element={<AdminCustomers />} />
        <Route path="accounts" element={<AdminAccounts />} />
        <Route path="transactions" element={<AdminTransactions />} />
        <Route path="failures" element={<AdminFailureRecordings />} />
        <Route path="audit-logs" element={<AdminAuditLogs />} />
      </Route>

      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  )
}
