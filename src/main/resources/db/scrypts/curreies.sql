create table currencies
(
    id        INTEGER primary key autoincrement,
    code      varchar      not null unique,
    full_name varchar(100) not null,
    sing      varchar      not null
);

