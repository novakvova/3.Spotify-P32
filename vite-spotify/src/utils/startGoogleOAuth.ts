import env from '../env'

export function startGoogleOAuth(): void {
    const apiUrl = env.API_URL.trim().replace(/\/+$/, '')
    window.location.assign(`${apiUrl}/api/auth/oauth/google/start`)
}
