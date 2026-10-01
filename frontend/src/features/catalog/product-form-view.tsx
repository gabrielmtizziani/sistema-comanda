"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Info } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useForm, useWatch } from "react-hook-form";
import { AdminCatalogGuard } from "./admin-catalog-guard";
import { catalogApi, type Category, type Product, type ProductInput, type ProductUnit, unitLabels } from "./catalog-api";
import styles from "./catalog.module.css";

interface FormFields {
  name: string;
  description: string;
  categoryId: string;
  sku: string;
  salePrice: string;
  costPrice: string;
  unit: ProductUnit;
  trackStock: boolean;
  initialStock: string;
  minimumStock: string;
}

const defaults: FormFields = { name: "", description: "", categoryId: "", sku: "", salePrice: "", costPrice: "", unit: "UNIT", trackStock: false, initialStock: "0", minimumStock: "0" };
const validMoney = (value: string) => /^\d{1,13}([,.]\d{1,2})?$/.test(value.trim()) || "Informe um valor válido com até 2 casas decimais.";
const validQuantity = (value: string) => /^\d{1,12}([,.]\d{1,3})?$/.test(value.trim()) || "Informe uma quantidade válida com até 3 casas decimais.";
const decimal = (value: string) => Number(value.trim().replace(",", "."));

export function ProductFormView({ id }: { id?: string }) { return <AdminCatalogGuard><ProductFormLoader id={id} /></AdminCatalogGuard>; }

function ProductFormLoader({ id }: { id?: string }) {
  const categories = useQuery({ queryKey: ["categories"], queryFn: catalogApi.categories });
  const product = useQuery({ queryKey: ["product", id], queryFn: () => catalogApi.product(id!), enabled: Boolean(id) });
  if (id && product.isError) return <div className={styles.empty}><h1>Produto indisponível</h1><p>{product.error.message}</p><Link href="/produtos">Voltar aos produtos</Link></div>;
  if (categories.isError) return <div className={styles.empty}><h1>Categorias indisponíveis</h1><p>{categories.error.message}</p><Link href="/produtos">Voltar aos produtos</Link></div>;
  if (categories.isPending || (id && !product.data)) return <p className={styles.feedback}>Carregando produto...</p>;
  return <ProductFormContent key={id ?? "new"} id={id} product={product.data} categories={categories.data} />;
}

function ProductFormContent({ id, product, categories }: { id?: string; product?: Product; categories: Category[] }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { register, handleSubmit, control, formState: { errors } } = useForm<FormFields>({ defaultValues: product ? {
    name: product.name, description: product.description ?? "", categoryId: product.categoryId,
    sku: product.sku ?? "", salePrice: String(product.salePrice), costPrice: product.costPrice === null ? "" : String(product.costPrice),
    unit: product.unit, trackStock: product.trackStock, initialStock: String(product.stockQuantity), minimumStock: String(product.minimumStock),
  } : defaults });
  const trackStock = useWatch({ control, name: "trackStock" });

  const save = useMutation({
    mutationFn: (fields: FormFields) => {
      const input: ProductInput = {
        name: fields.name.trim(), description: fields.description.trim() || null, categoryId: fields.categoryId,
        sku: fields.sku.trim() || null, salePrice: decimal(fields.salePrice), costPrice: fields.costPrice ? decimal(fields.costPrice) : null,
        unit: fields.unit, trackStock: fields.trackStock, minimumStock: fields.trackStock ? decimal(fields.minimumStock) : 0,
      };
      if (id) return catalogApi.updateProduct(id, input);
      input.initialStock = fields.trackStock ? decimal(fields.initialStock) : 0;
      return catalogApi.createProduct(input);
    },
    onSuccess: () => { queryClient.invalidateQueries({ queryKey: ["products"] }); router.push("/produtos"); },
  });

  return <div className={`${styles.page} ${styles.formPage}`}>
    <Link className={styles.backLink} href="/produtos"><ArrowLeft size={17} /> Produtos</Link>
    <div className={styles.heading}><div><h1>{id ? "Editar produto" : "Novo produto"}</h1><p>{id ? "Atualize os dados comerciais e de apresentação." : "Adicione um item ao catálogo do estabelecimento."}</p></div></div>
    {categories.length === 0 && <p className={styles.notice}><Info size={18} /> Você precisa <Link href="/categorias">criar uma categoria</Link> antes de salvar produtos.</p>}
    <form onSubmit={handleSubmit((fields) => save.mutate(fields))} noValidate>
      <section className={styles.formSection}><h2>Informações básicas</h2><div className={styles.formGrid}>
        <label className={`${styles.field} ${styles.spanTwo}`}><span>Nome do produto <b>*</b></span><input placeholder="Ex.: X-Bacon" maxLength={160} {...register("name", { required: "Informe o nome.", validate: (value) => Boolean(value.trim()) || "Informe o nome." })} />{errors.name && <small>{errors.name.message}</small>}</label>
        <label className={`${styles.field} ${styles.spanTwo}`}><span>Descrição</span><textarea rows={3} maxLength={500} placeholder="Detalhes para identificar o produto" {...register("description")} /></label>
        <label className={styles.field}><span>Categoria <b>*</b></span><select {...register("categoryId", { required: "Selecione uma categoria." })}><option value="">Selecione</option>{categories.filter((category) => category.active || category.id === product?.categoryId).map((category) => <option key={category.id} value={category.id}>{category.name}{category.active ? "" : " (inativa)"}</option>)}</select>{errors.categoryId && <small>{errors.categoryId.message}</small>}</label>
        <label className={styles.field}><span>SKU</span><input maxLength={80} placeholder="Código interno (opcional)" {...register("sku")} /></label>
      </div></section>

      <section className={styles.formSection}><h2>Venda</h2><div className={styles.formGrid}>
        <label className={styles.field}><span>Preço de venda (R$) <b>*</b></span><input inputMode="decimal" placeholder="0.00" {...register("salePrice", { required: "Informe o preço.", validate: validMoney })} />{errors.salePrice && <small>{errors.salePrice.message}</small>}</label>
        <label className={styles.field}><span>Custo (R$)</span><input inputMode="decimal" placeholder="Opcional" {...register("costPrice", { validate: (value) => !value || validMoney(value) })} />{errors.costPrice && <small>{errors.costPrice.message}</small>}</label>
        <label className={styles.field}><span>Unidade <b>*</b></span><select {...register("unit")}>{Object.entries(unitLabels).map(([value, label]) => <option value={value} key={value}>{label}</option>)}</select></label>
      </div></section>

      <section className={styles.formSection}><h2>Estoque</h2><label className={styles.toggleLabel}><input type="checkbox" {...register("trackStock")} /><span><strong>Controlar estoque</strong><small>Produtos controlados poderão ser filtrados por estoque baixo.</small></span></label>
        {trackStock && <div className={styles.formGrid}>
          {id ? <div className={styles.readonlyStock}><span>Estoque atual</span><strong>{product?.stockQuantity ?? 0}</strong><small>Alterações de quantidade serão feitas pela área de estoque.</small></div> : <label className={styles.field}><span>Estoque inicial</span><input inputMode="decimal" {...register("initialStock", { validate: validQuantity })} />{errors.initialStock && <small>{errors.initialStock.message}</small>}</label>}
          <label className={styles.field}><span>Estoque mínimo</span><input inputMode="decimal" {...register("minimumStock", { validate: validQuantity })} />{errors.minimumStock && <small>{errors.minimumStock.message}</small>}</label>
        </div>}
      </section>
      {save.isError && <p className={styles.error} role="alert">{save.error.message}</p>}
      <div className={styles.formActions}><Link className={styles.secondaryButton} href="/produtos">Cancelar</Link><button className={styles.primaryButton} disabled={save.isPending || !categories.some((category) => category.active || category.id === product?.categoryId)}>{save.isPending ? "Salvando..." : id ? "Salvar alterações" : "Criar produto"}</button></div>
    </form>
  </div>;
}
