"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { ArrowRight, Eye, EyeOff, LoaderCircle } from "lucide-react";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { ApiError } from "@/lib/api/client";
import { useAuth } from "./auth-context";
import { loginSchema, type LoginFormData } from "./auth-schema";
import styles from "./login.module.css";

export function LoginForm() {
  const router = useRouter();
  const { login, user, status, isLoggingIn } = useAuth();
  const [showPassword, setShowPassword] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [submittedLogin, setSubmittedLogin] = useState(false);
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: "", password: "" },
  });

  useEffect(() => {
    if (status === "authenticated" && !submittedLogin) {
      router.replace(user?.role === "SUPER_ADMIN" ? "/plataforma" : "/dashboard");
    }
  }, [router, status, submittedLogin, user?.role]);

  async function onSubmit(data: LoginFormData) {
    setFormError(null);
    setSubmittedLogin(true);

    try {
      const loggedIn = await login(data.email, data.password);
      router.replace(loggedIn.role === "SUPER_ADMIN" ? "/plataforma" : "/dashboard");
    } catch (error) {
      setSubmittedLogin(false);
      if (error instanceof ApiError) {
        setFormError(error.message);
        return;
      }
      setFormError("Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.");
    }
  }

  return (
    <form className={styles.form} onSubmit={handleSubmit(onSubmit)} noValidate>
      <div className={styles.heading}>
        <h1>Entre para começar</h1>
        <p>Use suas credenciais do estabelecimento.</p>
      </div>

      {formError && (
        <div className={styles.alert} role="alert">
          <strong>Não foi possível entrar.</strong>
          <span>{formError}</span>
        </div>
      )}

      <div className={styles.field}>
        <label htmlFor="email">E-mail</label>
        <input
          id="email"
          type="email"
          autoComplete="email"
          inputMode="email"
          placeholder="voce@estabelecimento.com"
          aria-invalid={Boolean(errors.email)}
          aria-describedby={errors.email ? "email-error" : undefined}
          {...register("email")}
        />
        {errors.email && <span id="email-error">{errors.email.message}</span>}
      </div>

      <div className={styles.field}>
        <label htmlFor="password">Senha</label>
        <div className={styles.passwordField}>
          <input
            id="password"
            type={showPassword ? "text" : "password"}
            autoComplete="current-password"
            placeholder="Digite sua senha"
            aria-invalid={Boolean(errors.password)}
            aria-describedby={errors.password ? "password-error" : undefined}
            {...register("password")}
          />
          <button
            type="button"
            onClick={() => setShowPassword((visible) => !visible)}
            aria-label={showPassword ? "Ocultar senha" : "Mostrar senha"}
          >
            {showPassword ? <EyeOff size={19} /> : <Eye size={19} />}
          </button>
        </div>
        {errors.password && <span id="password-error">{errors.password.message}</span>}
      </div>

      <button className={styles.submit} type="submit" disabled={isLoggingIn || status === "loading"}>
        {isLoggingIn ? (
          <>
            <LoaderCircle className={styles.spinner} size={20} />
            Entrando...
          </>
        ) : (
          <>
            Entrar
            <ArrowRight size={20} />
          </>
        )}
      </button>
    </form>
  );
}
