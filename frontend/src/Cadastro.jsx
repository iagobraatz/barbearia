import { useCallback, useEffect, useState } from 'react'
import { api } from './api'

const regras = {
  nome: { maxLength: 100 }, telefone: { maxLength: 20 },
  preco: { min: 0, step: '0.01' }, duracaoMinutos: { min: 1, step: 1 },
}
const formatar = (campo, v) =>
  campo === 'preco' ? v.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
    : campo === 'duracaoMinutos' ? `${v} min` : v

export default function Cadastro({ rota, titulo, campos, somenteLeitura }) {
  const [itens, setItens] = useState([])
  const [form, setForm] = useState({})
  const [erro, setErro] = useState('')
  const [ocupado, setOcupado] = useState(false)

  const carregar = useCallback(
    () => api('/' + rota).then(setItens).catch(x => setErro(x.message)), [rota])
  useEffect(() => { carregar() }, [carregar])

  async function executar(acao) {
    setOcupado(true)
    try { setErro(''); await acao(); await carregar() } catch (x) { setErro(x.message) }
    setOcupado(false)
  }

  return (
    <>
      <h1>{titulo}</h1>
      {!somenteLeitura && <form onSubmit={e => {
        e.preventDefault()
        executar(async () => { await api(form.id ? `/${rota}/${form.id}` : '/' + rota, form.id ? 'PUT' : 'POST', form); setForm({}) })
      }}>
        {campos.map(([nome, rotulo, tipo]) => (
          <input key={nome} aria-label={rotulo} placeholder={rotulo} type={tipo || 'text'} {...regras[nome]}
            required={nome !== 'telefone'} value={form[nome] ?? ''}
            onChange={e => setForm({ ...form, [nome]: e.target.value })} />
        ))}
        <button disabled={ocupado}>{form.id ? 'Salvar' : 'Adicionar'}</button>
        {form.id && <button type="button" onClick={() => setForm({})}>Cancelar</button>}
      </form>}
      <p className="erro" role="alert">{erro}</p>
      <ul>
        {itens.map(i => (
          <li key={i.id}>
            <span>{campos.filter(([n]) => i[n] != null && i[n] !== '').map(([n]) => formatar(n, i[n])).join(', ')}</span>
            {!somenteLeitura && <>
            <button onClick={() => setForm(i)}>Editar</button>
            <button disabled={ocupado} onClick={() => confirm('Excluir este item?') && executar(async () => {
              await api(`/${rota}/${i.id}`, 'DELETE')
              if (form.id === i.id) setForm({})
            })}>Excluir</button>
            </>}
          </li>
        ))}
      </ul>
    </>
  )
}
