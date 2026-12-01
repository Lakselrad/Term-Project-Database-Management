-- Critical Hit: database schema
-- Games come from the PlayMyData dataset (IGDB metadata).

create database if not exists critical_hit;
use critical_hit;

create table if not exists user (
    user_id int auto_increment,
    username varchar(20) not null,
    password_hash varchar(255) not null,
    display_name varchar(40) not null,
    bio varchar(255) not null default '',
    joined_on date not null,
    primary key (user_id),
    unique (username),
    check (char_length(username) >= 3)
);

-- genre_id and platform_id keep the numbers used in genres.csv and platforms.csv.
create table if not exists genre (
    genre_id int auto_increment,
    name varchar(50) not null,
    primary key (genre_id),
    unique (name)
);

create table if not exists platform (
    platform_id int auto_increment,
    name varchar(100) not null,
    primary key (platform_id),
    unique (name)
);

-- game_id keeps the "id" from the dataset. Titles are not unique in the data.
-- rating and the hours columns are empty when the dataset has no value.
create table if not exists game (
    game_id int auto_increment,
    title varchar(255) not null,
    summary text,
    storyline text,
    rating decimal(5,2),
    hours_main decimal(7,2),
    hours_extra decimal(7,2),
    hours_completionist decimal(7,2),
    primary key (game_id)
);

create table if not exists game_genre (
    game_id int,
    genre_id int,
    primary key (game_id, genre_id),
    foreign key (game_id) references game(game_id) on delete cascade,
    foreign key (genre_id) references genre(genre_id)
);

create table if not exists game_platform (
    game_id int,
    platform_id int,
    primary key (game_id, platform_id),
    foreign key (game_id) references game(game_id) on delete cascade,
    foreign key (platform_id) references platform(platform_id)
);

-- Each user can write at most one review per game.
create table if not exists review (
    review_id int auto_increment,
    user_id int not null,
    game_id int not null,
    rating int not null,
    title varchar(100) not null,
    body varchar(2000) not null,
    created_at date not null,
    edited boolean not null default false,
    primary key (review_id),
    unique (user_id, game_id),
    foreign key (user_id) references user(user_id) on delete cascade,
    foreign key (game_id) references game(game_id) on delete cascade,
    check (rating between 1 and 5)
);

create table if not exists helpful_vote (
    review_id int,
    user_id int,
    primary key (review_id, user_id),
    foreign key (review_id) references review(review_id) on delete cascade,
    foreign key (user_id) references user(user_id) on delete cascade
);

create table if not exists library_entry (
    user_id int,
    game_id int,
    status varchar(10) not null,
    added_on date not null,
    primary key (user_id, game_id),
    foreign key (user_id) references user(user_id) on delete cascade,
    foreign key (game_id) references game(game_id) on delete cascade,
    check (status in ('Playing', 'Completed', 'Wishlist', 'Dropped'))
);