# Gramática do Flazeiro (CP2) + cálculo de FIRST/FOLLOW + verificação LL(1)
EPS = 'ε'

def _mk():
    g = {}
    def P(nt, *alts): g[nt] = [a.split() if a != 'ε' else [] for a in alts]
    return g, P

def G_final():
    g, P = _mk()
    P('programa', 'lista_decl EOF')
    P('lista_decl', 'decl lista_decl', 'ε')
    P('decl', 'tipo ID decl_resto', 'VOID ID func_resto')
    P('decl_resto', 'func_resto', 'var_resto')
    P('func_resto', 'LPAREN params RPAREN bloco')
    P('var_resto', 'init_opt SEMI')
    P('init_opt', 'ASSIGN expr', 'ε')
    P('tipo', 'INT', 'DOUBLE', 'BOOL', 'CHAR', 'STRING_TYPE')
    P('params', 'lista_params', 'ε')
    P('lista_params', 'param lista_params_cauda')
    P('lista_params_cauda', 'COMMA param lista_params_cauda', 'ε')
    P('param', 'tipo ID')
    P('bloco', 'LBRACE lista_cmd RBRACE')
    P('lista_cmd', 'cmd lista_cmd', 'ε')
    P('cmd', 'decl_local', 'if_cmd', 'while_cmd', 'return_cmd', 'bloco', 'ID cmd_id SEMI')
    P('cmd_id', 'ASSIGN expr', 'LPAREN args RPAREN')
    P('decl_local', 'tipo ID var_resto')
    P('if_cmd', 'IF LPAREN expr RPAREN bloco else_opt')
    P('else_opt', 'ELSE else_corpo', 'ε')
    P('else_corpo', 'bloco', 'if_cmd')
    P('while_cmd', 'WHILE LPAREN expr RPAREN bloco')
    P('return_cmd', 'RETURN ret_valor SEMI')
    P('ret_valor', 'expr', 'ε')
    P('args', 'lista_args', 'ε')
    P('lista_args', 'expr lista_args_cauda')
    P('lista_args_cauda', 'COMMA expr lista_args_cauda', 'ε')
    P('expr', 'or_expr')
    P('or_expr', 'and_expr or_cauda')
    P('or_cauda', 'OR and_expr or_cauda', 'ε')
    P('and_expr', 'eq_expr and_cauda')
    P('and_cauda', 'AND eq_expr and_cauda', 'ε')
    P('eq_expr', 'rel_expr eq_cauda')
    P('eq_cauda', 'EQ rel_expr eq_cauda', 'NEQ rel_expr eq_cauda', 'ε')
    P('rel_expr', 'add_expr rel_cauda')
    P('rel_cauda', 'LT add_expr rel_cauda', 'LE add_expr rel_cauda', 'GT add_expr rel_cauda', 'GE add_expr rel_cauda', 'ε')
    P('add_expr', 'mul_expr add_cauda')
    P('add_cauda', 'PLUS mul_expr add_cauda', 'MINUS mul_expr add_cauda', 'ε')
    P('mul_expr', 'unario mul_cauda')
    P('mul_cauda', 'STAR unario mul_cauda', 'SLASH unario mul_cauda', 'ε')
    P('unario', 'NOT unario', 'MINUS unario', 'primario')
    P('primario', 'NUM', 'STRING_LIT', 'CHAR_LIT', 'TRUE', 'FALSE', 'LPAREN expr RPAREN', 'ID primario_id')
    P('primario_id', 'LPAREN args RPAREN', 'ε')
    return g, 'programa'

def G_antes():
    """Primeira versão 'natural': recursão à esquerda, sem fatoração, else ambíguo."""
    g, P = _mk()
    P('programa', 'lista_decl EOF')
    P('lista_decl', 'decl lista_decl', 'ε')
    P('decl', 'tipo ID LPAREN params RPAREN bloco', 'tipo ID init_opt SEMI', 'VOID ID LPAREN params RPAREN bloco')
    P('init_opt', 'ASSIGN expr', 'ε')
    P('tipo', 'INT', 'DOUBLE', 'BOOL', 'CHAR', 'STRING_TYPE')
    P('params', 'lista_params', 'ε')
    P('lista_params', 'lista_params COMMA param', 'param')
    P('param', 'tipo ID')
    P('bloco', 'LBRACE lista_cmd RBRACE')
    P('lista_cmd', 'cmd lista_cmd', 'ε')
    P('cmd', 'tipo ID init_opt SEMI', 'if_cmd', 'WHILE LPAREN expr RPAREN cmd', 'RETURN ret_valor SEMI', 'bloco',
      'ID ASSIGN expr SEMI', 'ID LPAREN args RPAREN SEMI')
    P('if_cmd', 'IF LPAREN expr RPAREN cmd else_opt')
    P('else_opt', 'ELSE cmd', 'ε')
    P('ret_valor', 'expr', 'ε')
    P('args', 'lista_args', 'ε')
    P('lista_args', 'lista_args COMMA expr', 'expr')
    P('expr', 'expr OR and_expr', 'and_expr')
    P('and_expr', 'and_expr AND eq_expr', 'eq_expr')
    P('eq_expr', 'eq_expr EQ rel_expr', 'eq_expr NEQ rel_expr', 'rel_expr')
    P('rel_expr', 'rel_expr LT add_expr', 'rel_expr LE add_expr', 'rel_expr GT add_expr', 'rel_expr GE add_expr', 'add_expr')
    P('add_expr', 'add_expr PLUS mul_expr', 'add_expr MINUS mul_expr', 'mul_expr')
    P('mul_expr', 'mul_expr STAR unario', 'mul_expr SLASH unario', 'unario')
    P('unario', 'NOT unario', 'MINUS unario', 'primario')
    P('primario', 'NUM', 'STRING_LIT', 'CHAR_LIT', 'TRUE', 'FALSE', 'LPAREN expr RPAREN', 'ID', 'ID LPAREN args RPAREN')
    return g, 'programa'

def analyze(g, start):
    nts = set(g)
    nullable = set()
    changed = True
    while changed:
        changed = False
        for a, alts in g.items():
            if a in nullable: continue
            for alt in alts:
                if all(s in nullable for s in alt):
                    nullable.add(a); changed = True; break
    first = {a: set() for a in nts}
    changed = True
    while changed:
        changed = False
        for a, alts in g.items():
            for alt in alts:
                for s in alt:
                    f = first[s] if s in nts else {s}
                    n = len(first[a]); first[a] |= f
                    if len(first[a]) != n: changed = True
                    if s not in nullable: break
    def first_seq(seq):
        out, null = set(), True
        for s in seq:
            out |= first[s] if s in nts else {s}
            if s in nts and s in nullable: continue
            null = False; break
        return out, null
    follow = {a: set() for a in nts}
    follow[start].add('$')
    changed = True
    while changed:
        changed = False
        for a, alts in g.items():
            for alt in alts:
                for i, s in enumerate(alt):
                    if s not in nts: continue
                    f, null = first_seq(alt[i+1:])
                    add = set(f)
                    if null: add |= follow[a]
                    n = len(follow[s]); follow[s] |= add
                    if len(follow[s]) != n: changed = True
    return nullable, first, follow, first_seq

def check_ll1(g, start):
    nullable, first, follow, first_seq = analyze(g, start)
    res = {}
    for a, alts in g.items():
        firsts = [first_seq(alt) for alt in alts]
        viol_a = []
        for i in range(len(alts)):
            for j in range(i+1, len(alts)):
                inter = firsts[i][0] & firsts[j][0]
                if inter: viol_a.append((i, j, inter))
        nul_idx = [i for i, (f, n) in enumerate(firsts) if n]
        viol_b = len(nul_idx) > 1
        viol_c = []
        if nul_idx:
            for i, (f, n) in enumerate(firsts):
                if i in nul_idx: continue
                inter = f & follow[a]
                if inter: viol_c.append((i, inter))
        res[a] = (viol_a, viol_b, viol_c, firsts, nul_idx)
    return res

def fmt(s):
    return '{ ' + ', '.join(sorted(s)) + ' }'

if __name__ == '__main__':
    g, st = G_final()
    nullable, first, follow, _ = analyze(g, st)
    res = check_ll1(g, st)
    print('== FINAL ==')
    bad = {a: r[:3] for a, r in res.items() if r[0] or r[1] or r[2]}
    print('violações:', bad if bad else 'nenhuma')
    for a in g:
        print(f'{a:20s} null={str(a in nullable):5s} FIRST={fmt(first[a])}  FOLLOW={fmt(follow[a])}')
    print('\n== ANTES ==')
    g0, st0 = G_antes()
    res0 = check_ll1(g0, st0)
    for a, r in res0.items():
        va, vb, vc = r[:3]
        if va or vb or vc:
            print(a, '(a):', [(i, j, sorted(x)) for i, j, x in va], '(b):', vb, '(c):', [(i, sorted(x)) for i, x in vc])
