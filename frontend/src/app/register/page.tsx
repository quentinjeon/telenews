'use client';

import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useMutation } from '@tanstack/react-query';
import { useRouter } from 'next/navigation';
import { useEffect } from 'react';
import { toast } from 'sonner';
import Link from 'next/link';
import { Lock, User, Mail, IdCard } from 'lucide-react';

import { extractErrorMessage } from '@/shared/api/errorMessage';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { authApi } from '@/features/auth/api/authApi';
import { useAuthStore } from '@/features/auth/stores/authStore';

const registerSchema = z.object({
  username: z.string().min(3, '아이디는 3자 이상 입력해주세요').max(50),
  password: z.string().min(8, '비밀번호는 8자 이상 입력해주세요'),
  email: z
    .union([z.string().email('올바른 이메일 형식이 아닙니다'), z.literal('')])
    .optional(),
  displayName: z.string().max(100).optional(),
});

type RegisterFormData = z.infer<typeof registerSchema>;

export default function RegisterPage() {
  const router = useRouter();
  const { isAuthenticated, setAuth } = useAuthStore();

  // 회원가입 직후엔 온보딩으로 → 관심종목 5개 선택 → /me. 가입 흐름의
  // "관심종목 5개 등록하고 시작하기" CTA 와 정합. 이미 로그인된 사람이
  // /register 로 다시 진입하면 동일하게 온보딩으로 보내서 관심종목이
  // 비어 있으면 보강할 기회를 준다.
  useEffect(() => {
    if (isAuthenticated) {
      router.replace('/onboarding');
    }
  }, [isAuthenticated, router]);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<RegisterFormData>({
    resolver: zodResolver(registerSchema),
  });

  const registerMutation = useMutation({
    mutationFn: (data: RegisterFormData) =>
      authApi.register({
        username: data.username,
        password: data.password,
        email: data.email || undefined,
        displayName: data.displayName || undefined,
      }),
    onSuccess: (response) => {
      if (response.success && response.data) {
        setAuth({
          accessToken: response.data.accessToken,
          refreshToken: response.data.refreshToken,
          username: response.data.username,
          role: response.data.role,
          userId: response.data.userId ?? null,
        });
        toast.success('회원가입 완료 · 관심종목 등록을 이어갑니다');
        router.push('/onboarding');
      } else {
        toast.error(response.error?.message ?? '회원가입에 실패했습니다');
      }
    },
    onError: (error) => {
      toast.error(extractErrorMessage(error, '회원가입에 실패했습니다'));
    },
  });

  const onSubmit = (data: RegisterFormData) => {
    registerMutation.mutate(data);
  };

  return (
    <div className="flex min-h-[calc(100vh-3.5rem)] items-center justify-center px-4">
      <Card className="w-full max-w-md">
        <CardHeader className="text-center">
          <div className="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-full bg-primary/10">
            <IdCard className="h-7 w-7 text-primary" />
          </div>
          <CardTitle className="text-2xl">회원가입</CardTitle>
          <CardDescription>
            가입 후 60초 안에 관심종목 5개를 선택하고 첫 Brief를 받게 됩니다.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <div className="space-y-2">
              <Label htmlFor="username">아이디 *</Label>
              <div className="relative">
                <User className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                <Input
                  id="username"
                  placeholder="myusername"
                  className="pl-9"
                  {...register('username')}
                />
              </div>
              {errors.username && (
                <p className="text-xs text-destructive">{errors.username.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label htmlFor="password">비밀번호 * (8자 이상)</Label>
              <div className="relative">
                <Lock className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                <Input
                  id="password"
                  type="password"
                  placeholder="••••••••"
                  className="pl-9"
                  {...register('password')}
                />
              </div>
              {errors.password && (
                <p className="text-xs text-destructive">{errors.password.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label htmlFor="email">이메일 (선택)</Label>
              <div className="relative">
                <Mail className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
                <Input
                  id="email"
                  type="email"
                  placeholder="you@example.com"
                  className="pl-9"
                  {...register('email')}
                />
              </div>
              {errors.email && (
                <p className="text-xs text-destructive">{errors.email.message}</p>
              )}
            </div>

            <div className="space-y-2">
              <Label htmlFor="displayName">표시 이름 (선택)</Label>
              <Input
                id="displayName"
                placeholder="홍길동"
                {...register('displayName')}
              />
            </div>

            <Button
              type="submit"
              className="w-full"
              disabled={registerMutation.isPending}
            >
              {registerMutation.isPending ? '가입 중...' : '회원가입'}
            </Button>

            <p className="text-center text-sm text-muted-foreground">
              이미 계정이 있으신가요?{' '}
              <Link href="/login" className="text-primary hover:underline">
                로그인
              </Link>
            </p>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
