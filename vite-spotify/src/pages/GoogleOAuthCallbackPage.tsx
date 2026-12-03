import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { useAppDispatch } from '../store/hooks'
import { setCredentials } from '../store/slices/authSlice'
import { useGoogleExchangeMutation } from '../services/auth/authApi'
import { authErrorMessage } from '../utils/authErrorMessage'

export default function GoogleOAuthCallbackPage() {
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
            setError('Посилання для входу недійсне. Спробуйте увійти через Google ще раз.')
            return
        }

        window.history.replaceState({}, '', window.location.pathname)

        exchangeCode({ code })
            .unwrap()
            .then((response) => {
                if (!response.user) {
                    setError('Не вдалося завантажити дані облікового запису. Спробуйте ще раз.')
                    return
                }
                dispatch(setCredentials({ token: response.token, user: response.user }))
                navigate('/', { replace: true })
            })
            .catch((requestError: unknown) => {
                setError(
                    authErrorMessage(
                        requestError,
                        'Не вдалося завершити вхід через Google. Спробуйте ще раз.'
                    )
                )
            })
    }, [code, dispatch, exchangeCode, navigate])

    return (
        <main
            className="min-h-screen w-full flex flex-col items-center justify-center px-4 py-12 text-white"
            style={{ backgroundColor: '#280a3a', fontFamily: "'Inter', sans-serif" }}
        >
            <section className="w-full max-w-[355px] text-center">
                {error ? (
                    <>
                        <h1 className="text-2xl font-semibold">Не вдалося увійти</h1>
                        <p role="alert" className="mt-4 text-sm text-red-300">{error}</p>
                        <Link className="mt-6 inline-block font-bold underline" to="/login">
                            Повернутися до входу
                        </Link>
                    </>
                ) : (
                    <p role="status" className="text-lg font-semibold">
                        Завершуємо вхід через Google…
                    </p>
                )}
            </section>
        </main>
    )
}
