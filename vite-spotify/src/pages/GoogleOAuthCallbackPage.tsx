import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { useAppDispatch } from '../store/hooks'
import { setCredentials } from '../store/slices/authSlice'
import { useGoogleExchangeMutation } from '../services/auth/authApi'
import { authErrorMessage } from '../utils/authErrorMessage'

export default function GoogleOAuthCallbackPage() {
    const { t } = useTranslation()
    const [searchParams] = useSearchParams()
    const navigate = useNavigate()
    const dispatch = useAppDispatch()
    const [exchangeCode] = useGoogleExchangeMutation()
    const [error, setError] = useState('')
    const started = useRef(false)
    const code = searchParams.get('code')

    useEffect(() => {
        if (started.current) return
        started.current = true

        if (!code) {
            setError(t('googleAuth.callbackInvalidLink'))
            return
        }

        window.history.replaceState({}, '', window.location.pathname)

        exchangeCode({ code })
            .unwrap()
            .then((response) => {
                if (!response.user) {
                    setError(t('googleAuth.callbackMissingUser'))
                    return
                }
                dispatch(setCredentials({ token: response.token, user: response.user }))
                navigate('/', { replace: true })
            })
            .catch((requestError: unknown) => {
                setError(
                    authErrorMessage(
                        requestError,
                        t('googleAuth.callbackFailed')
                    )
                )
            })
    }, [code, dispatch, exchangeCode, navigate, t])

    return (
        <main className="min-h-screen w-full flex flex-col items-center justify-center px-4 py-12 text-white bg-sonora-dark font-inter">
            <section className="w-full max-w-sm text-center">
                {error ? (
                    <>
                        <h1 className="text-2xl font-semibold">{t('googleAuth.failedTitle')}</h1>
                        <p role="alert" className="mt-4 text-sm text-red-300">{error}</p>
                        <Link className="mt-6 inline-block font-bold underline" to="/login">
                            {t('googleAuth.backToLogin')}
                        </Link>
                    </>
                ) : (
                    <p role="status" className="text-lg font-semibold">
                        {t('googleAuth.completingLogin')}
                    </p>
                )}
            </section>
        </main>
    )
}
