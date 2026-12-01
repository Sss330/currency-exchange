create table currencies
(
    id        INTEGER primary key autoincrement,
    code      varchar(3)   not null unique,
    full_name varchar(100) not null,
    sing      varchar      not null
);

