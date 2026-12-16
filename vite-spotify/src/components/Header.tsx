import React, { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import imgLogoSonora042 from '../assets/home/logo-sonora.png'
import { Menu, X } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import { useAppDispatch, useAppSelector } from '../store/hooks'
import { logout, selectCurrentUser, selectIsAdmin, selectIsAuthenticated } from '../store/slices/authSlice'
import { toggleLanguage } from '../store/slices/languageSlice'

const PLAN_ITEMS = [
    { title: 'Individual', descKey: 'individual', redirectlink: '/premium' },
    { title: 'Duo', descKey: 'duo', redirectlink: '/premium/duo' },
    { title: 'Family', descKey: 'family', redirectlink: '/premium/family' },
    { title: 'Student', descKey: 'student', redirectlink: '/premium/student' },
    { title: 'Kids+', descKey: 'kids', redirectlink: '/premium/kids' },
] as const

export const Header: React.FC = () => {
    const { t } = useTranslation()
    const dispatch = useAppDispatch()
    const isAuthenticated = useAppSelector(selectIsAuthenticated)
    const isAdmin = useAppSelector(selectIsAdmin)
    const user = useAppSelector(selectCurrentUser)
    const [openPremium, setOpenPremium] = useState(false)
    const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
    const premiumRef = useRef<HTMLDivElement>(null)
    const navigate = useNavigate()

    const displayName = user?.fullName || user?.username || user?.email || t('header.profile')
    const userInitial = displayName.charAt(0).toUpperCase()

    useEffect(() => {
        const handleClickOutside = (e: MouseEvent) => {
            if (premiumRef.current && !premiumRef.current.contains(e.target as Node)) {
                setOpenPremium(false)
            }
        }
        document.addEventListener('mousedown', handleClickOutside)
        return () => document.removeEventListener('mousedown', handleClickOutside)
    }, [])

    const showAdminLink = isAuthenticated && isAdmin

    return (
        <header className="w-full relative z-40 bg-sonora-dark">
            <div
                className={`max-w-[1440px] mx-auto h-[75px] flex items-center justify-between gap-6 py-2.5 ${
                    showAdminLink
                        ? 'px-4 sm:px-8 lg:px-10 xl:px-24'
                        : 'px-4 sm:px-8 lg:px-16 xl:pl-[85px] xl:pr-[170px]'
                }`}
            >
                <Link to="/player" className="relative shrink-0 w-[115px] h-[25px] overflow-hidden">
                    <img
                        alt="Sonora"
                        className="absolute max-w-none w-[104.35%] h-[480%] -top-[164.21%] -left-[2.4%]"
                        src={imgLogoSonora042}
                    />
                </Link>

                <nav
                    className={`hidden lg:flex items-center justify-end xl:justify-center text-white shrink-0 ${
                        showAdminLink ? 'gap-5 xl:gap-9' : 'gap-6 xl:gap-[50px]'
                    }`}
                >
                    <div ref={premiumRef} className="relative shrink-0">
                        <button
                            type="button"
                            onClick={() => setOpenPremium((v) => !v)}
                            className="cursor-pointer flex flex-col font-semibold justify-center text-base text-left hover:opacity-80 transition-opacity"
                        >
                            <span className="leading-normal whitespace-nowrap">
                                {t('header.premiumPlans')}
                            </span>
                        </button>

                        {openPremium && (
                            <div className="absolute left-0 top-10 w-80 sm:w-96 shadow-xl z-50">
                                {PLAN_ITEMS.map((plan) => (
                                    <button
                                        key={plan.title}
                                        type="button"
                                        onClick={() => {
                                            navigate(plan.redirectlink)
                                            setOpenPremium(false)
                                        }}
                                        className="h-24 w-full bg-sonora-dark transition-colors flex flex-col gap-3.5 items-start justify-center px-3.5 text-left text-white cursor-pointer hover:brightness-125"
                                    >
                                        <span className="font-bold text-base leading-6">
                                            {plan.title}
                                        </span>
                                        <span className="font-normal text-sm leading-5">
                                            {t(`header.planDesc.${plan.descKey}`)}
                                        </span>
                                    </button>
                                ))}
                            </div>
                        )}
                    </div>

                    <Link to="/support" className="flex flex-col font-semibold justify-center shrink-0 text-base cursor-pointer hover:opacity-80 transition-opacity">
                        <span className="leading-normal">{t('header.support')}</span>
                    </Link>

                    <Link to="/download" className="flex flex-col font-semibold justify-center shrink-0 text-base cursor-pointer hover:opacity-80 transition-opacity">
                        <span className="leading-normal">{t('header.download')}</span>
                    </Link>

                    {isAuthenticated ? (
                        <>
                            {isAdmin && (
                                <Link
                                    to="/admin"
                                    className="font-semibold shrink-0 whitespace-nowrap text-base text-sonora-light hover:opacity-80 transition-opacity"
                                >
                                    {t('admin.openAdmin')}
                                </Link>
                            )}

                            <Link
                                to="/me"
                                className="flex items-center gap-2.5 font-semibold shrink-0 text-base cursor-pointer hover:opacity-80 transition-opacity"
                            >
                                <span className="w-8 h-8 rounded-full flex items-center justify-center font-bold text-sm text-black bg-white shrink-0">
                                    {userInitial}
                                </span>
                                <span className="leading-normal">{displayName}</span>
                            </Link>

                            <button
                                type="button"
                                onClick={() => dispatch(logout())}
                                className="flex flex-col font-semibold justify-center shrink-0 text-base cursor-pointer hover:opacity-80 transition-opacity"
                            >
                                <span className="leading-normal">{t('header.logOut')}</span>
                            </button>
                        </>
                    ) : (
                        <>
                            <Link to="/register" className="flex flex-col font-semibold justify-center shrink-0 text-base cursor-pointer hover:opacity-80 transition-opacity">
                                <span className="leading-normal">{t('header.signUp')}</span>
                            </Link>

                            <Link to="/login" className="flex flex-col font-semibold justify-center shrink-0 text-base cursor-pointer hover:opacity-80 transition-opacity">
                                <span className="leading-normal">{t('header.logIn')}</span>
                            </Link>
                        </>
                    )}

                    <button
                        type="button"
                        onClick={() => dispatch(toggleLanguage())}
                        className="flex flex-col font-normal justify-center shrink-0 text-sm text-right cursor-pointer hover:opacity-80 transition-opacity"
                    >
                        <span className="leading-[22px]">{t('header.langShort')}</span>
                    </button>
                </nav>

                <button
                    type="button"
                    onClick={() => setMobileMenuOpen((v) => !v)}
                    className="lg:hidden text-white p-2 rounded-lg hover:bg-white/10 transition-colors cursor-pointer"
                    aria-label={t('header.menu')}
                >
                    {mobileMenuOpen ? <X size={24} /> : <Menu size={24} />}
                </button>
            </div>

            {mobileMenuOpen && (
                <div className="lg:hidden bg-sonora-dark border-t border-white/10 px-6 py-5 flex flex-col gap-4 text-white">
                    <button
                        type="button"
                        onClick={() => setOpenPremium((v) => !v)}
                        className="flex items-center justify-between font-semibold text-base text-left py-1 cursor-pointer"
                    >
                        <span>{t('header.premiumPlans')}</span>
                        <span className="text-xs opacity-70">{openPremium ? '▲' : '▼'}</span>
                    </button>
                    {openPremium && (
                        <div className="flex flex-col gap-2 pl-3 border-l border-white/20">
                            {PLAN_ITEMS.map((plan) => (
                                <Link
                                    key={plan.title}
                                    to={plan.redirectlink}
                                    onClick={() => {
                                        setOpenPremium(false)
                                        setMobileMenuOpen(false)
                                    }}
                                    className="text-left py-1.5"
                                >
                                    <p className="font-bold text-sm">{plan.title}</p>
                                    <p className="text-xs opacity-80">{t(`header.planDesc.${plan.descKey}`)}</p>
                                </Link>
                            ))}
                        </div>
                    )}
                    <Link
                        to="/support"
                        onClick={() => setMobileMenuOpen(false)}
                        className="font-semibold text-base py-1 cursor-pointer"
                    >
                        {t('header.support')}
                    </Link>
                    <Link
                        to="/download"
                        onClick={() => setMobileMenuOpen(false)}
                        className="font-semibold text-base py-1 cursor-pointer"
                    >
                        {t('header.download')}
                    </Link>
                    {isAuthenticated ? (
                        <>
                            {isAdmin && (
                                <Link
                                    to="/admin"
                                    onClick={() => setMobileMenuOpen(false)}
                                    className="font-semibold text-base py-1 text-sonora-light cursor-pointer"
                                >
                                    {t('admin.panelTitle')}
                                </Link>
                            )}
                            <Link
                                to="/me"
                                onClick={() => setMobileMenuOpen(false)}
                                className="flex items-center gap-2.5 font-semibold text-base py-1 cursor-pointer"
                            >
                                <span className="w-7 h-7 rounded-full flex items-center justify-center font-bold text-sm text-black bg-white shrink-0">
                                    {userInitial}
                                </span>
                                <span>{displayName}</span>
                            </Link>
                            <button
                                type="button"
                                onClick={() => {
                                    dispatch(logout())
                                    setMobileMenuOpen(false)
                                }}
                                className="font-semibold text-base py-1 text-left cursor-pointer"
                            >
                                {t('header.logOut')}
                            </button>
                        </>
                    ) : (
                        <>
                            <Link
                                to="/register"
                                onClick={() => setMobileMenuOpen(false)}
                                className="font-semibold text-base py-1 cursor-pointer"
                            >
                                {t('header.signUp')}
                            </Link>
                            <Link
                                to="/login"
                                onClick={() => setMobileMenuOpen(false)}
                                className="font-semibold text-base py-1 cursor-pointer"
                            >
                                {t('header.logIn')}
                            </Link>
                        </>
                    )}
                    <button
                        type="button"
                        onClick={() => dispatch(toggleLanguage())}
                        className="text-sm opacity-80 pt-1 border-t border-white/10 text-left cursor-pointer hover:opacity-100"
                    >
                        {t('header.langMenu')}
                    </button>
                </div>
            )}
        </header>
    )
}
