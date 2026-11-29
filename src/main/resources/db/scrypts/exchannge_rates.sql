create table exchange_rates
(
    id                 integer primary key autoincrement,
    base_currency_id   bigint     not null references currencies (id),
    target_currency_id bigint     not null references currencies (id),
    rate               decimal(6) not null
);