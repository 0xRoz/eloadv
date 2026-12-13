# Atribuição

O verificador em `contracts/verifier` adapta a função de verificação Groth16 do [modelo oficial da Caatinga 3.14.2](https://github.com/Dione-b/caatinga/tree/934efd0bfefd8087785b76d29d96420410b52c79/packages/core/scaffolds/zk-verifier), que por sua vez segue o [exemplo Groth16 do Soroban](https://github.com/stellar/soroban-examples/tree/main/groth16_verifier). O circuito `circuits/main.circom` é do EloADV e usa SHA-256 e componentes da [circomlib 2.0.5](https://github.com/iden3/circomlib/tree/cff5ab6288b55ef23602221694a6a38a0239dcc0). O script confere o SHA-256 do arquivo da biblioteca antes de extrair a dependência.

## MIT License

Copyright (c) Caatinga contributors

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
