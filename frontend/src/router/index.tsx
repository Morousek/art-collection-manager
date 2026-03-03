import { createBrowserRouter } from 'react-router'
import AuthSplitLayout from '../components/layouts/AuthSplitLayout'
import AuthCardLayout from '../components/layouts/AuthCardLayout'
import ProtectedRoute from './ProtectedRoute'
import LoginPage from '../pages/auth/LoginPage'
import RegisterPage from '../pages/auth/RegisterPage'
import CheckEmailPage from '../pages/auth/CheckEmailPage'
import VerifyEmailPage from '../pages/auth/VerifyEmailPage'
import ForgotPasswordPage from '../pages/auth/ForgotPasswordPage'
import ResetPasswordPage from '../pages/auth/ResetPasswordPage'
import DashboardPage from '../pages/dashboard/DashboardPage'

export const router = createBrowserRouter([
  {
    element: <AuthSplitLayout />,
    children: [
      { path: '/login',    element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
    ],
  },
  {
    element: <AuthCardLayout />,
    children: [
      { path: '/check-email',     element: <CheckEmailPage /> },
      { path: '/verify',          element: <VerifyEmailPage /> },
      { path: '/forgot-password', element: <ForgotPasswordPage /> },
      { path: '/reset-password',  element: <ResetPasswordPage /> },
    ],
  },
  {
    element: <ProtectedRoute />,
    children: [
      { path: '/', element: <DashboardPage /> },
    ],
  },
])
