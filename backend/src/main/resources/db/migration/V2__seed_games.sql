INSERT INTO games (id, name, slug, publisher, provider, status, status_reason, documentation_url, capabilities, platforms, icon_key)
VALUES
(
    'destiny2',
    'Destiny 2',
    'destiny-2',
    'Bungie',
    'bungie',
    'REQUIRES_CREDENTIALS',
    'Requiere BUNGIE_API_KEY, BUNGIE_CLIENT_ID y BUNGIE_CLIENT_SECRET. La vinculación usa OAuth oficial de Bungie.',
    'https://bungie-net.github.io/multi/',
    '["PROFILE","STATISTICS","INVENTORY","EQUIPMENT","MATCH_HISTORY","CHALLENGES","RANKING","CLAN"]'::jsonb,
    '["xbox","playstation","steam","pc"]'::jsonb,
    'destiny2'
),
(
    'league-of-legends',
    'League of Legends',
    'league-of-legends',
    'Riot Games',
    'riot',
    'REQUIRES_CREDENTIALS',
    'Requiere RIOT_API_KEY. Un producto de terceros en producción necesita aprobación y Riot Sign On. Una clave de desarrollo solo cubre datos públicos con límites estrictos.',
    'https://developer.riotgames.com/',
    '["PROFILE","STATISTICS","MATCH_HISTORY","RANKING","COMPARISON"]'::jsonb,
    '["pc"]'::jsonb,
    'lol'
),
(
    'valorant',
    'VALORANT',
    'valorant',
    'Riot Games',
    'riot',
    'REQUIRES_APPROVAL',
    'Los datos de jugador de VALORANT no están disponibles en la API pública de Riot sin una asociación y aprobación específicas.',
    'https://developer.riotgames.com/',
    '["PROFILE","STATISTICS","MATCH_HISTORY","RANKING"]'::jsonb,
    '["pc"]'::jsonb,
    'valorant'
),
(
    'steam',
    'Steam',
    'steam',
    'Valve',
    'steam',
    'REQUIRES_CREDENTIALS',
    'Requiere STEAM_API_KEY. Solo se consultan perfiles y estadísticas públicas. Los juegos con privacidad restringida no devolverán logros ni stats.',
    'https://steamcommunity.com/dev',
    '["PROFILE","STATISTICS","INVENTORY"]'::jsonb,
    '["pc"]'::jsonb,
    'steam'
),
(
    'call-of-duty',
    'Call of Duty',
    'call-of-duty',
    'Activision',
    'activision',
    'PLANNED',
    'No hay una API oficial estable para terceros. VYRAID no usa scraping ni endpoints comunitarios no autorizados. Esta ficha queda preparada para una integración futura.',
    NULL,
    '[]'::jsonb,
    '["pc","xbox","playstation"]'::jsonb,
    'cod'
);
