import { Outlet } from 'react-router'
import galleryImage from '../../assets/svatoslav_bohm_kampa.jpg'

export default function AuthSplitLayout() {
  return (
    <div className="min-h-screen grid grid-cols-2">
      <div className="flex flex-col justify-center items-end pr-16 pl-8 bg-slate-50 py-12">
        <div className="w-full max-w-sm">
          <Outlet />
        </div>
      </div>
      <div className="relative overflow-hidden">
        <img
          src={galleryImage}
          alt="Galerie moderního umění"
          className="absolute inset-0 w-full h-full object-cover"
        />
      </div>
    </div>
  )
}
