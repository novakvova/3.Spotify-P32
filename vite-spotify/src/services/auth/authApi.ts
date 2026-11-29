import { createApi } from '@reduxjs/toolkit/query/react'
import { createBaseQuery } from '../../utils/createBaseQuery'
import type {
    IAuthResponse,
    IEmailCheckResponse,
    IForgotPasswordResponse,
    IGoogleRegistrationPreview,
    ILoginStartResponse,
    IRegisterRequest,
    IResetPasswordResponse,
} from '../../types/IAuthResponse'
import type { Gender } from '../../types/IUser'
import type { IProfile } from '../../types/IProfile.ts'

export const authApi = createApi({
    reducerPath: 'authApi',
    baseQuery: createBaseQuery,
    tagTypes: ['Profile'],
    endpoints: (builder) => ({
        checkEmail: builder.mutation<IEmailCheckResponse, { email: string }>({
            query: (body) => ({
                url: '/api/auth/email-check',
                method: 'POST',
                body,
            }),
        }),

        register: builder.mutation<IAuthResponse, IRegisterRequest>({
            query: (body) => ({
                url: '/api/auth/register',
                method: 'POST',
                body,
            }),
        }),

        loginEmail: builder.mutation<ILoginStartResponse, { email: string }>({
            query: (body) => ({
                url: '/api/auth/login/email',
                method: 'POST',
                body,
            }),
        }),

        loginWithCode: builder.mutation<IAuthResponse, { email: string; code: string }>({
            query: (body) => ({
                url: '/api/auth/login/code',
                method: 'POST',
                body,
            }),
        }),

        loginWithPassword: builder.mutation<IAuthResponse, { email: string; password: string }>({
            query: (body) => ({
                url: '/api/auth/login/password',
                method: 'POST',
                body,
            }),
        }),

        googleExchange: builder.mutation<IAuthResponse, { code: string }>({
            query: (body) => ({
                url: '/api/auth/oauth/google/exchange',
                method: 'POST',
                body,
            }),
        }),

        googleRegistrationPreview: builder.mutation<
            IGoogleRegistrationPreview,
            { code: string }
        >({
            query: (body) => ({
                url: '/api/auth/oauth/google/registration/preview',
                method: 'POST',
                body,
            }),
        }),

        completeGoogleRegistration: builder.mutation<
            IAuthResponse,
            { code: string; fullName: string; birthDate: string; gender: Gender }
        >({
            query: (body) => ({
                url: '/api/auth/oauth/google/complete',
                method: 'POST',
                body,
            }),
        }),

        forgotPassword: builder.mutation<IForgotPasswordResponse, { email: string }>({
            query: (body) => ({
                url: '/api/auth/password/forgot',
                method: 'POST',
                body,
            }),
        }),

        resetPassword: builder.mutation<
            IResetPasswordResponse,
            { resetToken: string; newPassword: string }
        >({
            query: (body) => ({
                url: '/api/auth/password/reset',
                method: 'POST',
                body,
            }),
        }),

        login: builder.mutation<IAuthResponse, { username: string; password: string }>({
            query: (body) => ({
                url: '/login',
                method: 'POST',
                body,
            }),
        }),

        getProfile: builder.query<IProfile, void>({
            query: () => '/profile',
            providesTags: ['Profile'],
        }),

        updateProfile: builder.mutation<IProfile, FormData>({
            query: (formData) => ({
                url: '/profile/update',
                method: 'PUT',
                body: formData,
            }),
            invalidatesTags: ['Profile'],
        }),
    }),
})

export const {
    useCheckEmailMutation,
    useRegisterMutation,
    useLoginEmailMutation,
    useLoginWithCodeMutation,
    useLoginWithPasswordMutation,
    useGoogleExchangeMutation,
    useGoogleRegistrationPreviewMutation,
    useCompleteGoogleRegistrationMutation,
    useForgotPasswordMutation,
    useResetPasswordMutation,
    useLoginMutation,
    useGetProfileQuery,
    useUpdateProfileMutation,
} = authApi
