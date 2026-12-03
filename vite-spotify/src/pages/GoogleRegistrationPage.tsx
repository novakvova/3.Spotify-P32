import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { useAppDispatch } from '../store/hooks'
import { setCredentials } from '../store/slices/authSlice'
import {
    useCompleteGoogleRegistrationMutation,
    useGoogleRegistrationPreviewMutation,
} from '../services/auth/authApi'
import { authErrorMessage } from '../utils/authErrorMessage'
import type { Gender } from '../types/IUser'

const GENDERS: Array<{ value: Gender; label: string }> = [
    { value: 'MALE', label: 'Чоловіча' },
    { value: 'FEMALE', label: 'Жіноча' },
    { value: 'OTHER', label: 'Інша' },
    { value: 'NONEBINARY', label: 'Небінарна' },
    { value: 'UNDISCLOSED', label: 'Не хочу вказувати' },
]

function yesterdayAsDateInputValue(): string {
    const yesterday = new Date()
    yesterday.setDate(yesterday.getDate() - 1)
    const year = yesterday.getFullYear()
    const month = String(yesterday.getMonth() + 1).padStart(2, '0')
    const day = String(yesterday.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
}

export default function GoogleRegistrationPage() {
    const [searchParams] = useSearchParams()
    const navigate = useNavigate()
    const dispatch = useAppDispatch()
    const [loadPreview] = useGoogleRegistrationPreviewMutation()
    const [completeRegistration, { isLoading: isSubmitting }] =
        useCompleteGoogleRegistrationMutation()
    const [fullName, setFullName] = useState('')
    const [birthDate, setBirthDate] = useState('')
    const [gender, setGender] = useState<Gender | ''>('')
    const [email, setEmail] = useState('')
    const [error, setError] = useState('')
    const [isLoading, setIsLoading] = useState(true)
    const started = useRef(false)
    const code = searchParams.get('code')

    useEffect(() => {
        if (started.current) return
        started.current = true

        if (!code) {
            setError('Посилання для реєстрації недійсне. Спробуйте ще раз через Google.')
            setIsLoading(false)
            return
        }

        window.history.replaceState({}, '', window.location.pathname)

        loadPreview({ code })
            .unwrap()
            .then((preview) => {
                setEmail(preview.email)
                setFullName(preview.fullName ?? '')
            })
            .catch((requestError: unknown) => {
                setError(
                    authErrorMessage(
                        requestError,
                        'Не вдалося отримати дані Google. Спробуйте ще раз.'
                    )
                )
            })
            .finally(() => setIsLoading(false))
    }, [code, loadPreview])

    const handleGenderChange = (value: string) => {
        const selected = GENDERS.find((option) => option.value === value)
        setGender(selected?.value ?? '')
    }

    const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
        event.preventDefault()
        setError('')

        if (!code || !fullName.trim() || !birthDate || !gender) {
            setError('Заповніть усі обов’язкові поля.')
            return
        }

        try {
            const response = await completeRegistration({
                code,
                fullName: fullName.trim(),
                birthDate,
                gender,
            }).unwrap()

            if (!response.user) {
                setError('Акаунт створено, але не вдалося отримати дані користувача. Увійдіть ще раз.')
                return
            }

            dispatch(setCredentials({ token: response.token, user: response.user }))
            navigate('/', { replace: true })
        } catch (requestError: unknown) {
            setError(
                authErrorMessage(
                    requestError,
                    'Не вдалося завершити реєстрацію. Перевірте дані або почніть її знову.'
                )
            )
        }
    }

    return (
        <main
            className="min-h-screen w-full flex flex-col items-center px-4 py-12 text-white"
            style={{ backgroundColor: '#280a3a', fontFamily: "'Inter', sans-serif" }}
        >
            <section className="w-full max-w-[420px] mt-12">
                <Link to="/" className="block text-center text-2xl font-bold">
                    Sonora
                </Link>
                <h1 className="mt-8 text-center text-2xl font-semibold">
                    Розкажіть про себе
                </h1>

                {isLoading ? (
                    <p role="status" className="mt-8 text-center">Завантажуємо дані Google…</p>
                ) : error && !email ? (
                    <div className="mt-8 text-center">
                        <p role="alert" className="text-sm text-red-300">{error}</p>
                        <Link className="mt-6 inline-block font-bold underline" to="/login">
                            Повернутися до входу
                        </Link>
                    </div>
                ) : (
                    <form onSubmit={handleSubmit} className="mt-8 flex flex-col gap-5">
                        <div>
                            <label htmlFor="google-email" className="mb-2 block text-sm font-semibold">
                                Електронна пошта
                            </label>
                            <input
                                id="google-email"
                                type="email"
                                value={email}
                                readOnly
                                className="w-full rounded border border-white/60 bg-white/10 px-4 py-3 text-white"
                            />
                        </div>

                        <div>
                            <label htmlFor="google-full-name" className="mb-2 block text-sm font-semibold">
                                Ім’я
                            </label>
                            <input
                                id="google-full-name"
                                type="text"
                                maxLength={120}
                                required
                                value={fullName}
                                onChange={(event) => setFullName(event.target.value)}
                                className="w-full rounded border border-white/60 bg-transparent px-4 py-3 text-white"
                            />
                        </div>

                        <div>
                            <label htmlFor="google-birth-date" className="mb-2 block text-sm font-semibold">
                                Дата народження
                            </label>
                            <input
                                id="google-birth-date"
                                type="date"
                                min="1900-01-01"
                                max={yesterdayAsDateInputValue()}
                                required
                                value={birthDate}
                                onChange={(event) => setBirthDate(event.target.value)}
                                className="w-full rounded border border-white/60 bg-white px-4 py-3 text-black"
                            />
                        </div>

                        <div>
                            <label htmlFor="google-gender" className="mb-2 block text-sm font-semibold">
                                Стать
                            </label>
                            <select
                                id="google-gender"
                                required
                                value={gender}
                                onChange={(event) => handleGenderChange(event.target.value)}
                                className="w-full rounded border border-white/60 bg-[#280a3a] px-4 py-3 text-white"
                            >
                                <option value="" disabled>Оберіть варіант</option>
                                {GENDERS.map((option) => (
                                    <option key={option.value} value={option.value}>
                                        {option.label}
                                    </option>
                                ))}
                            </select>
                        </div>

                        {error && <p role="alert" className="text-sm text-red-300">{error}</p>}

                        <button
                            type="submit"
                            disabled={isSubmitting}
                            className="mt-2 rounded-full bg-white px-6 py-3 font-bold text-black disabled:opacity-60"
                        >
                            {isSubmitting ? 'Зачекайте…' : 'Завершити реєстрацію'}
                        </button>
                    </form>
                )}
            </section>
        </main>
    )
}
