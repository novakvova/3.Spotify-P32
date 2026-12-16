import React from 'react'
import { Link, useLocation } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { useAppDispatch } from '../store/hooks'
import { toggleLanguage } from '../store/slices/languageSlice'
import imgLogoSonora042 from '../assets/home/logo-sonora.png'
import imgFaceb from '../assets/home/faceb.svg'
import imgInst from '../assets/home/inst.svg'
import imgTikTok from '../assets/home/tiktok.svg'

type FooterProps = {
    // Без верхнього відступу (головна: футер одразу під останньою секцією, як у Figma)
    flush?: boolean
}

export const Footer: React.FC<FooterProps> = ({ flush = false }) => {
    const location = useLocation()
    const { t } = useTranslation()
    const dispatch = useAppDispatch()

    const getColors = () => {
        const path = location.pathname

        if (path === '/') return { inst: '#6B309B', fb: '#CD51CA', tiktok: '#E869CA' }
        if (path.includes('/duo')) return { inst: '#6B309B', fb: '#6B309B', tiktok: '#6B309B' }
        if (path.includes('/family')) return { inst: '#E869CA', fb: '#E869CA', tiktok: '#E869CA' }
        if (path.includes('/about')) return { inst: '#E869CA', fb: '#E869CA', tiktok: '#E869CA' }
        if (path.includes('/student')) return { inst: '#6829C6', fb: '#6829C6', tiktok: '#6829C6' }
        if (path.includes('/kids')) return { inst: '#AA71FF', fb: '#AA71FF', tiktok: '#AA71FF' }
        if (path.includes('/support')) return { inst: '#AA71FF', fb: '#AA71FF', tiktok: '#AA71FF' }
        if (path.includes('/player')) return { inst: '#6829C6', fb: '#AA71FF', tiktok: '#E869CA' }

        return {
            inst: '#E869CA',
            fb: '#6B309B',
            tiktok: '#6829C6',
        }
    }

    const colors = getColors()

    return (
        <footer className={`w-full bg-sonora-dark ${flush ? '' : 'mt-12 md:mt-24'}`}>
            <div className="max-w-[1440px] mx-auto flex flex-col gap-5 items-start px-6 sm:px-12 lg:px-16 xl:px-[170px] py-16 md:py-24 xl:py-[160px]">
                <div className="flex flex-col xl:flex-row gap-12 xl:gap-[85px] items-start relative shrink-0 w-full">
                    <Link to="/player" className="relative shrink-0 w-[115px] h-[25px] overflow-hidden">
                        <img
                            alt="Sonora"
                            className="absolute max-w-none w-[104.35%] h-[480%] -top-[164.21%] -left-[2.4%]"
                            src={imgLogoSonora042}
                        />
                    </Link>

                    <div className="grid grid-cols-2 sm:grid-cols-4 xl:flex gap-10 sm:gap-8 xl:gap-[70px] items-start text-base text-white w-full max-w-2xl xl:w-[625px] shrink-0">
                        <div className="flex flex-col gap-[30px] items-start shrink-0">
                            <div className="flex flex-col font-bold justify-center w-full">
                                <p className="leading-[25px]">{t('footer.company')}</p>
                            </div>
                            <Link to="/about" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.about')}</span>
                            </Link>
                            <Link to="/about" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.jobs')}</span>
                            </Link>
                        </div>

                        <div className="flex flex-col gap-[30px] items-start shrink-0">
                            <div className="flex flex-col font-bold justify-center w-full">
                                <p className="leading-[25px]">{t('footer.communities')}</p>
                            </div>
                            <Link to="/community" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.forArtists')}</span>
                            </Link>
                            <Link to="/community" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.creators')}</span>
                            </Link>
                            <Link to="/community" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.authors')}</span>
                            </Link>
                            <Link to="/community" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.developers')}</span>
                            </Link>
                            <Link to="/community" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.advertising')}</span>
                            </Link>
                            <Link to="/community" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.investors')}</span>
                            </Link>
                            <Link to="/community" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.vendors')}</span>
                            </Link>
                        </div>

                        <div className="flex flex-col gap-[30px] items-start shrink-0">
                            <div className="flex flex-col font-bold justify-center w-full">
                                <p className="leading-[25px]">{t('footer.usefulLinks')}</p>
                            </div>
                            <Link to="/support" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.support')}</span>
                            </Link>
                            <Link to="/player" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.webPlayer')}</span>
                            </Link>
                            <Link to="/support" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.mobileApp')}</span>
                            </Link>
                            <Link to="/player" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">{t('footer.importMusic')}</span>
                            </Link>
                        </div>

                        <div className="flex flex-col gap-[30px] items-start shrink-0">
                            <div className="flex flex-col font-bold justify-center w-full">
                                <p className="leading-[25px]">{t('footer.plans')}</p>
                            </div>
                            <Link to="/premium" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">Premium</span>
                            </Link>
                            <Link to="/premium/duo" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">Duo</span>
                            </Link>
                            <Link to="/premium/family" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">Family</span>
                            </Link>
                            <Link to="/premium/student" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">Student</span>
                            </Link>
                            <Link to="/songs" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">Free</span>
                            </Link>
                            <Link to="/premium/kids" className="flex flex-col font-normal justify-center w-full hover:underline">
                                <span className="leading-[30px]">Kids+</span>
                            </Link>
                        </div>
                    </div>

                    <div className="flex gap-5 items-center relative shrink-0">
                        <a
                            href="https://www.instagram.com"
                            target="_blank"
                            rel="noopener noreferrer"
                            aria-label="Instagram"
                            className="relative shrink-0 w-[50px] h-[50px] flex items-center justify-center hover:opacity-85 transition-opacity"
                        >
                            <svg preserveAspectRatio="none" overflow="visible" className="block absolute inset-0" width="50" height="50" viewBox="0 0 50 50" fill="none" xmlns="http://www.w3.org/2000/svg">
                                <circle cx="25" cy="25" r="25" fill={colors.inst} />
                            </svg>
                            <div className="relative z-10 w-[25px] h-[25px] pointer-events-none">
                                <img alt="Instagram" className="block w-full h-full" src={imgInst} />
                            </div>
                        </a>

                        <a
                            href="https://www.facebook.com"
                            target="_blank"
                            rel="noopener noreferrer"
                            aria-label="Facebook"
                            className="relative shrink-0 w-[50px] h-[50px] flex items-center justify-center hover:opacity-85 transition-opacity"
                        >
                            <svg preserveAspectRatio="none" overflow="visible" className="block absolute inset-0" width="50" height="50" viewBox="0 0 50 50" fill="none" xmlns="http://www.w3.org/2000/svg">
                                <circle cx="25" cy="25" r="25" fill={colors.fb} />
                            </svg>
                            <div className="relative z-10 w-[25px] h-[25px] pointer-events-none">
                                <img alt="Facebook" className="block w-full h-full" src={imgFaceb} />
                            </div>
                        </a>

                        <a
                            href="https://www.tiktok.com"
                            target="_blank"
                            rel="noopener noreferrer"
                            aria-label="TikTok"
                            className="relative shrink-0 w-[50px] h-[50px] flex items-center justify-center hover:opacity-85 transition-opacity"
                        >
                            <svg preserveAspectRatio="none" overflow="visible" className="block absolute inset-0" width="50" height="50" viewBox="0 0 50 50" fill="none" xmlns="http://www.w3.org/2000/svg">
                                <circle cx="25" cy="25" r="25" fill={colors.tiktok} />
                            </svg>
                            <div className="relative z-10 w-[25px] h-[25px] pointer-events-none">
                                <img alt="TikTok" className="block w-full h-full" src={imgTikTok} />
                            </div>
                        </a>
                    </div>
                </div>

                <div className="bg-[#6B309B] h-[3px] rounded-[5px] shrink-0 w-full" />

                <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4 w-full font-normal text-sm leading-[22px] text-white">
                    <p>{t('footer.copyright')}</p>
                    <div className="flex flex-wrap gap-x-5 gap-y-2 items-center">
                        <span>{t('footer.terms')}</span>
                        <span>{t('footer.privacy')}</span>
                        <span>{t('footer.cookies')}</span>
                    </div>
                    <button
                        type="button"
                        onClick={() => dispatch(toggleLanguage())}
                        className="text-left md:text-right cursor-pointer hover:opacity-80 transition-opacity"
                    >
                        {t('header.langShort')}
                    </button>
                </div>
            </div>
        </footer>
    )
}
