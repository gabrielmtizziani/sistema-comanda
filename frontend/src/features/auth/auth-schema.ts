import { z } from "zod";

export const loginSchema = z.object({
  email: z.string().trim().min(1, "Informe seu e-mail.").max(254, "E-mail muito longo.").email("Digite um e-mail válido."),
  password: z.string().min(1, "Informe sua senha.").max(72, "Senha muito longa."),
});

export type LoginFormData = z.infer<typeof loginSchema>;
