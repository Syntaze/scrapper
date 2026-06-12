# safe-profile-scraper

Projeto Java + Selenium para coletar dados de perfis/postagens em sites que você tem autorização para acessar.

## Importante
- Prefira API oficial quando existir.
- Os seletores CSS em `src/main/resources/config.properties` são fictícios e precisam ser adaptados ao site real.

## Como rodar
1. Abra no IntelliJ como projeto Maven.
2. Edite `src/main/resources/config.properties`.
3. Edite `profiles.txt` na raiz do projeto.
4. Configure as variáveis de ambiente:
   - `SCRAPER_USER`
   - `SCRAPER_PASS`
5. Rode a classe `com.karen.scraper.Main`.

## Saída
Os arquivos serão salvos em:
- `output/profiles.csv`
- `output/posts.csv`
- `output/images/...`


## Entidades

O projeto usa duas entidades separadas em arquivos próprios:

- `Perfil.java`: dados gerais do perfil, como posts, seguidores e seguindo.
- `Post.java`: dados de cada post, como imagem, descrição, likes, comentários e data.
