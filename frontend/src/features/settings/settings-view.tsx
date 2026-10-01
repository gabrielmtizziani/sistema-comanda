"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Building2, Printer, ShieldCheck } from "lucide-react";
import { useState, type FormEvent } from "react";
import { useAuth } from "@/features/auth/auth-context";
import { settingsApi, type TenantSettings } from "./settings-api";
import styles from "./settings.module.css";

type SettingsForm = Omit<TenantSettings, "tradeName" | "taxId" | "phone" | "whatsapp" | "address" | "logoUrl"> & {
  tradeName: string;
  taxId: string;
  phone: string;
  whatsapp: string;
  address: string;
  logoUrl: string;
};

const toForm = (value: TenantSettings): SettingsForm => ({
  ...value,
  tradeName: value.tradeName ?? "",
  taxId: value.taxId ?? "",
  phone: value.phone ?? "",
  whatsapp: value.whatsapp ?? "",
  address: value.address ?? "",
  logoUrl: value.logoUrl ?? "",
});

const optional = (value: string) => value.trim() || null;

export function SettingsView() {
  const { user } = useAuth();
  const settings = useQuery({ queryKey: ["tenant-settings"], queryFn: settingsApi.get, enabled: user?.role === "ADMIN" });

  if (user?.role !== "ADMIN") return <p className={styles.feedback}>Somente administradores podem alterar configurações.</p>;
  if (settings.isError) return <div className={styles.error} role="alert">Não foi possível carregar as configurações: {settings.error.message} <button onClick={() => settings.refetch()}>Tentar novamente</button></div>;
  if (!settings.data) return <p className={styles.feedback}>Carregando configurações...</p>;
  return <SettingsEditor initial={settings.data} />;
}

function SettingsEditor({ initial }: { initial: TenantSettings }) {
  const client = useQueryClient();
  const [form, setForm] = useState<SettingsForm>(() => toForm(initial));
  const [notice, setNotice] = useState("");

  const save = useMutation({
    mutationFn: () => {
      return settingsApi.update({
        ...form,
        name: form.name.trim(),
        tradeName: optional(form.tradeName),
        taxId: optional(form.taxId),
        phone: optional(form.phone),
        whatsapp: optional(form.whatsapp),
        address: optional(form.address),
        logoUrl: optional(form.logoUrl),
      });
    },
    onSuccess: (updated) => {
      client.setQueryData(["tenant-settings"], updated);
      setForm(toForm(updated));
      setNotice("Configurações salvas. Os próximos comprovantes usarão estes dados.");
    },
    onError: () => setNotice(""),
  });

  function update<K extends keyof SettingsForm>(key: K, value: SettingsForm[K]) {
    setNotice("");
    setForm((current) => ({ ...current, [key]: value }));
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    save.mutate();
  }

  return <div className={styles.page}>
    <header className={styles.heading}>
      <div><h1>Configurações</h1><p>Dados que identificam o estabelecimento e orientam o fechamento no caixa.</p></div>
      <span className={styles.adminBadge}><ShieldCheck size={16} /> Apenas ADMIN</span>
    </header>

    <form onSubmit={submit} className={styles.form}>
      <section className={styles.section} aria-labelledby="identity-heading">
        <div className={styles.sectionTitle}><Building2 size={21} /><div><h2 id="identity-heading">Estabelecimento</h2><p>Estes dados aparecem nos comprovantes operacionais.</p></div></div>
        <div className={styles.grid}>
          <label className={styles.field}><span>Nome *</span><input required maxLength={120} value={form.name} onChange={(event) => update("name", event.target.value)} /></label>
          <label className={styles.field}><span>Nome fantasia</span><input maxLength={120} value={form.tradeName} onChange={(event) => update("tradeName", event.target.value)} /></label>
          <label className={styles.field}><span>CNPJ</span><input inputMode="numeric" maxLength={18} value={form.taxId} onChange={(event) => update("taxId", event.target.value)} placeholder="Opcional" /></label>
          <label className={styles.field}><span>Telefone</span><input type="tel" maxLength={25} value={form.phone} onChange={(event) => update("phone", event.target.value)} /></label>
          <label className={styles.field}><span>WhatsApp</span><input type="tel" maxLength={25} value={form.whatsapp} onChange={(event) => update("whatsapp", event.target.value)} /></label>
          <label className={`${styles.field} ${styles.wide}`}><span>Endereço</span><input maxLength={500} value={form.address} onChange={(event) => update("address", event.target.value)} /></label>
          <label className={`${styles.field} ${styles.wide}`}><span>URL da logo</span><input type="url" maxLength={500} value={form.logoUrl} onChange={(event) => update("logoUrl", event.target.value)} placeholder="https://..." /><small>A imagem deve estar disponível por um endereço público.</small></label>
        </div>
      </section>

      <section className={styles.section} aria-labelledby="print-heading">
        <div className={styles.sectionTitle}><Printer size={21} /><div><h2 id="print-heading">Impressão</h2><p>Escolha a largura da bobina usada no navegador.</p></div></div>
        <fieldset className={styles.paperChoices}><legend>Largura do papel</legend>
          {([58, 80] as const).map((width) => <label key={width} className={form.printWidthMm === width ? styles.paperSelected : styles.paper}>
            <input type="radio" name="printWidthMm" checked={form.printWidthMm === width} onChange={() => update("printWidthMm", width)} />
            <strong>{width} mm</strong><span>{width === 58 ? "Bobina compacta" : "Bobina padrão"}</span>
          </label>)}
        </fieldset>
        <p className={styles.hint}>Configure também a mesma largura no driver da impressora. A impressão é feita pelo navegador.</p>
      </section>

      <section className={styles.section} aria-labelledby="operation-heading">
        <div className={styles.sectionTitle}><ShieldCheck size={21} /><div><h2 id="operation-heading">Operação</h2><p>Regras aplicadas pelo backend a cada venda.</p></div></div>
        <label className={styles.switchRow}><span><strong>Exigir caixa aberto para vender</strong><small>Se desativado, Pix e cartão podem fechar sem caixa. Pagamento em dinheiro continua exigindo caixa aberto.</small></span><input type="checkbox" checked={form.requireOpenCash} onChange={(event) => update("requireOpenCash", event.target.checked)} /></label>
        <div className={styles.rules}><p><strong>Descontos</strong><span>Somente ADMIN pode aplicar, conforme a regra da operação.</span></p><p><strong>Estoque</strong><span>O controle é definido em cada produto.</span></p><p><strong>Mesas</strong><span>O vínculo da comanda com uma mesa é opcional.</span></p></div>
      </section>

      {save.isError && <p className={styles.error} role="alert">Não foi possível salvar: {save.error.message}</p>}
      {notice && <p className={styles.notice} role="status">{notice}</p>}
      <div className={styles.actions}><button type="submit" className={styles.primary} disabled={save.isPending || !form.name.trim()}>{save.isPending ? "Salvando..." : "Salvar configurações"}</button></div>
    </form>
  </div>;
}
