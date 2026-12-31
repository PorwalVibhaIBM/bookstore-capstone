-- Seed catalogue data (categories, brands/publishers, books).

INSERT INTO categories (name, slug) VALUES
    ('Fiction', 'fiction'),
    ('Non-Fiction', 'non-fiction'),
    ('Technology', 'technology'),
    ('Business', 'business'),
    ('Children', 'children');

INSERT INTO brands (name) VALUES
    ('Penguin Books'),
    ('HarperCollins'),
    ('Simon & Schuster'),
    ('O''Reilly Media'),
    ('Pearson'),
    ('Scholastic');

-- Fiction
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT '1984', 'George Orwell', 'A chilling dystopian novel about surveillance, propaganda and the fragility of truth.', 11.99, 40, 2, '#9d0208', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'fiction' AND b.name = 'Penguin Books';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Pride and Prejudice', 'Jane Austen', 'The witty classic of manners, marriage and misjudgement in Regency England.', 9.49, 35, 2, '#6a4c93', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'fiction' AND b.name = 'Penguin Books';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'To Kill a Mockingbird', 'Harper Lee', 'A young girl watches her lawyer father defend an innocent man in the American South.', 12.99, 30, 3, '#2a6f97', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'fiction' AND b.name = 'HarperCollins';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'The Alchemist', 'Paulo Coelho', 'A shepherd boy journeys to Egypt in search of treasure and discovers his personal legend.', 10.99, 50, 3, '#e07a1f', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'fiction' AND b.name = 'HarperCollins';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'The Great Gatsby', 'F. Scott Fitzgerald', 'Wealth, longing and illusion in the Jazz Age, told through the enigmatic Jay Gatsby.', 10.49, 28, 4, '#1b4332', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'fiction' AND b.name = 'Simon & Schuster';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Dune', 'Frank Herbert', 'Politics, religion and ecology collide on the desert planet Arrakis.', 14.99, 25, 5, '#c9a227', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'fiction' AND b.name = 'Penguin Books';

-- Non-Fiction
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Sapiens', 'Yuval Noah Harari', 'A sweeping history of humankind from the Stone Age to the present.', 16.99, 45, 3, '#ca6702', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'non-fiction' AND b.name = 'HarperCollins';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Educated', 'Tara Westover', 'A memoir of a woman who leaves a survivalist family to earn a PhD from Cambridge.', 15.49, 30, 4, '#0a9396', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'non-fiction' AND b.name = 'Simon & Schuster';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Atomic Habits', 'James Clear', 'Practical strategies for building good habits and breaking bad ones, one percent at a time.', 17.99, 60, 2, '#bb3e03', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'non-fiction' AND b.name = 'Penguin Books';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'A Brief History of Time', 'Stephen Hawking', 'From the Big Bang to black holes, cosmology explained for the curious reader.', 13.99, 22, 5, '#001219', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'non-fiction' AND b.name = 'Simon & Schuster';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'The Diary of a Young Girl', 'Anne Frank', 'The wartime diary of a Jewish girl hiding in Amsterdam.', 9.99, 26, 3, '#5f0f40', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'non-fiction' AND b.name = 'Penguin Books';

-- Technology
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Designing Data-Intensive Applications', 'Martin Kleppmann', 'The big ideas behind reliable, scalable and maintainable data systems.', 49.99, 20, 4, '#0b3954', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'technology' AND b.name = 'O''Reilly Media';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Clean Code', 'Robert C. Martin', 'A handbook of agile software craftsmanship for writing readable, maintainable code.', 39.99, 33, 3, '#3a5a40', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'technology' AND b.name = 'Pearson';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'The Pragmatic Programmer', 'Andrew Hunt & David Thomas', 'Timeless advice for becoming a more effective, adaptable developer.', 42.99, 27, 4, '#7b2cbf', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'technology' AND b.name = 'Pearson';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Learning Python', 'Mark Lutz', 'A thorough, example-driven introduction to the Python language.', 54.99, 18, 5, '#264653', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'technology' AND b.name = 'O''Reilly Media';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Kubernetes Up & Running', 'Brendan Burns et al.', 'Run and manage containerised applications on Kubernetes with confidence.', 44.99, 15, 6, '#326ce5', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'technology' AND b.name = 'O''Reilly Media';

-- Business
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'The Lean Startup', 'Eric Ries', 'How continuous experimentation helps build successful businesses.', 18.99, 32, 3, '#2d6a4f', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'business' AND b.name = 'HarperCollins';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Good to Great', 'Jim Collins', 'Why some companies make the leap to lasting greatness and others do not.', 19.99, 24, 4, '#6d597a', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'business' AND b.name = 'HarperCollins';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'How to Win Friends and Influence People', 'Dale Carnegie', 'Timeless principles for building relationships and persuading others.', 14.49, 38, 2, '#9b2226', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'business' AND b.name = 'Simon & Schuster';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Thinking, Fast and Slow', 'Daniel Kahneman', 'A tour of the two systems that drive how we think and decide.', 16.49, 29, 4, '#005f73', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'business' AND b.name = 'Penguin Books';

-- Children
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Harry Potter and the Sorcerer''s Stone', 'J.K. Rowling', 'A boy discovers he is a wizard and begins his first year at Hogwarts.', 12.99, 70, 2, '#7f1d1d', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'children' AND b.name = 'Scholastic';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Charlotte''s Web', 'E.B. White', 'A pig named Wilbur and a clever spider named Charlotte form an unlikely friendship.', 8.99, 42, 3, '#f4a261', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'children' AND b.name = 'HarperCollins';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'Matilda', 'Roald Dahl', 'A brilliant girl with a magical gift takes on a monstrous headmistress.', 8.49, 36, 3, '#e63946', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'children' AND b.name = 'Penguin Books';
INSERT INTO books (title, author, description, price, stock, lead_time_days, cover_color, category_id, brand_id)
SELECT 'The Hungry Caterpillar Collection', 'Eric Carle', 'A beloved picture-book classic about a very hungry caterpillar.', 7.99, 55, 2, '#52b788', c.id, b.id
FROM categories c, brands b WHERE c.slug = 'children' AND b.name = 'Scholastic';
