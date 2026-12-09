-- Gettit: database schema
-- The games, genres and platforms are a hand-picked set based on IGN reviews
-- (see datasource.txt).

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

-- rating is the critic score out of 5 (converted from IGN's 10-point score).
-- rating and the hours columns may be empty (NULL) when a game has no value.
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

-- Indexes (measurements in perf.txt).
-- review_game_rating: the per-game review statistics (AVG/COUNT of rating
-- grouped by game_id) and the rating breakdown read only this index.
-- Because it starts with game_id it also serves the review.game_id foreign key.
create index review_game_rating on review (game_id, rating);

-- review_created: the home page finds the newest reviews from this index
-- instead of sorting the whole review table.
create index review_created on review (created_at);
