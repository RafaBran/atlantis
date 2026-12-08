// Paleta das preparações. As chaves espelham CorPreparacao do backend; a ordem é a de escolha automática.
export type CorPreparacao = 'OCEANO' | 'CORAL' | 'MAR' | 'VIOLETA' | 'AMBAR' | 'ARDOSIA' | 'ROSA' | 'TURQUESA';

export const CORES_PREPARACAO: { chave: CorPreparacao; rotulo: string; hex: string }[] = [
  { chave: 'OCEANO', rotulo: 'Oceano', hex: '#2784a5' },
  { chave: 'CORAL', rotulo: 'Coral', hex: '#d9655b' },
  { chave: 'MAR', rotulo: 'Mar', hex: '#3f8f5b' },
  { chave: 'VIOLETA', rotulo: 'Violeta', hex: '#7a5fb5' },
  { chave: 'AMBAR', rotulo: 'Âmbar', hex: '#b8860b' },
  { chave: 'ARDOSIA', rotulo: 'Ardósia', hex: '#5c6b7a' },
  { chave: 'ROSA', rotulo: 'Rosa', hex: '#c4578a' },
  { chave: 'TURQUESA', rotulo: 'Turquesa', hex: '#14a3a0' },
];

export function hexDaCor(cor: CorPreparacao | null | undefined): string {
  return CORES_PREPARACAO.find((c) => c.chave === cor)?.hex ?? '#5c6b7a';
}

export function nomeDaCor(cor: CorPreparacao | null | undefined): string {
  return CORES_PREPARACAO.find((c) => c.chave === cor)?.rotulo ?? 'Sem cor';
}
