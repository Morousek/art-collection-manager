import { createBrowserRouter, Navigate } from 'react-router'
import ErrorPage from '../pages/ErrorPage'
import AuthSplitLayout from '../layouts/AuthSplitLayout'
import AuthCardLayout from '../layouts/AuthCardLayout'
import AppLayout from '../layouts/AppLayout'
import ProtectedRoute from './ProtectedRoute'
import LoginPage from '../pages/auth/LoginPage'
import RegisterPage from '../pages/auth/RegisterPage'
import CheckEmailPage from '../pages/auth/CheckEmailPage'
import VerifyEmailPage from '../pages/auth/VerifyEmailPage'
import ForgotPasswordPage from '../pages/auth/ForgotPasswordPage'
import ResetPasswordPage from '../pages/auth/ResetPasswordPage'
import AcceptInvitePage from '../pages/auth/AcceptInvitePage'
import DashboardPage from '../pages/dashboard/DashboardPage'
import CollectionsPage from '../pages/collections/CollectionsPage'
import CollectionDetailPage from '../pages/collections/CollectionDetailPage'
import ItemsPage from '../pages/items/ItemsPage'
import ItemDetailPage from '../pages/items/ItemDetailPage'
import AuthorsPage from '../pages/authors/AuthorsPage'
import AuthorDetailPage from '../pages/authors/AuthorDetailPage'
import GroupsPage from '../pages/groups/GroupsPage'
import GroupDetailPage from '../pages/groups/GroupDetailPage'
import LoansPage from '../pages/loans/LoansPage'
import LoanDetailPage from '../pages/loans/LoanDetailPage'
import CounterpartyDetailPage from '../pages/counterparties/CounterpartyDetailPage'
import SettingsPage from '../pages/settings/SettingsPage'
import ProfilePage from '../pages/profile/ProfilePage'

export const router = createBrowserRouter([
  {
    errorElement: <ErrorPage />,
    element: <AuthSplitLayout />,
    children: [
      { path: '/login',    element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
    ],
  },
  {
    errorElement: <ErrorPage />,
    element: <AuthCardLayout />,
    children: [
      { path: '/check-email',     element: <CheckEmailPage /> },
      { path: '/verify',          element: <VerifyEmailPage /> },
      { path: '/forgot-password',  element: <ForgotPasswordPage /> },
      { path: '/reset-password',   element: <ResetPasswordPage /> },
      { path: '/accept-invite',    element: <AcceptInvitePage /> },
    ],
  },
  {
    errorElement: <ErrorPage />,
    element: <ProtectedRoute />,
    children: [
      {
        element: <AppLayout />,
        children: [
          { index: true,            element: <Navigate to="/dashboard" replace /> },
          { path: '/dashboard',     element: <DashboardPage /> },
          { path: '/collections',      element: <CollectionsPage /> },
          { path: '/collections/:id', element: <CollectionDetailPage /> },
          { path: '/items',         element: <ItemsPage /> },
          { path: '/items/:id',     element: <ItemDetailPage /> },
          { path: '/authors',       element: <AuthorsPage /> },
          { path: '/authors/:id',   element: <AuthorDetailPage /> },
          { path: '/groups',        element: <GroupsPage /> },
          { path: '/groups/:id',    element: <GroupDetailPage /> },
          { path: '/loans',                   element: <LoansPage /> },
          { path: '/loans/:id',               element: <LoanDetailPage /> },
          { path: '/counterparties/:id',      element: <CounterpartyDetailPage /> },
          { path: '/settings',      element: <SettingsPage /> },
          { path: '/profile',       element: <ProfilePage /> },
        ],
      },
    ],
  },
])
