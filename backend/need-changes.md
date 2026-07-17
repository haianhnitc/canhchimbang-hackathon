# BUILD A LITERATURE BANK FEATURE

## REQUIREMENTS
Build a feature to store literature stimuli to use later

## DETAIL
1. Add a new table called `literature_author_bank` having those attributes:
- id (int)
- pen name (text)
- real name (text)
- country (text)
- period (text)
- url (text)
2. Add a new table called `literature_stimuli_bank` having those attributes:
- id (int)
- author id (int - `literature_author_bank` reference)
- name (text)
- content (text)
- url (text)
- type (enum: "POEM", "PROSE", "ADMINISTRATIVE_DOCUMENT", "LETTER")
- notes (json)
3. Adding necessary APIs to CRUD those entities
4. On Backoffice:
- Add a new module named "Literature Bank" having 2 tabs "Authors" and "Stimuli"
- Author tab:
  - Display a table list of author with information. User can view detail, edit and delete an author
  - Having a button to display create dialog. This dialog has 2 tabs: Manual and From JSON file.
The manual tab have inputs field to enter information. 
The from JSON File tab must read a json file having the following format:
```json
{
  "metadata": {
    "pen_name": "Nguyễn Bính",
    "real_name": "Nguyễn Trọng Bính",
    "birth_year": null,
    "death_year": null,
    "country": "Việt Nam",
    "period": "Hiện đại",
    "url": "https://www.thivien.net/Nguy%E1%BB%85n-B%C3%ADnh/author-RCNj-sNk__lhbIGhKuntfw"
  },
  "poems": [
    {
      "name": "Tương tư",
      "content": "Thôn Đoài[1] ngồi nhớ thôn Đông,\nMột người chín nhớ mười mong một người.\nGió mưa là bệnh của giời,\nTương tư là bệnh của tôi yêu nàng.\nHai thôn chung lại một làng,\nCớ sao bên ấy chẳng sang bên này?\nNgày qua ngày lại qua ngày,\nLá xanh nhuộm đã thành cây lá vàng.\nBảo rằng cách trở đò giang,\nKhông sang là chẳng đường sang đã đành.\nNhưng đây cách một đầu đình,\nCó xa xôi mấy mà tình xa xôi...\n\nTương tư thức mấy đêm rồi,\nBiết cho ai, hỏi ai người biết cho!\nBao giờ bến mới gặp đò?\nHoa khuê các bướm giang hồ gặp nhau?\n\nNhà em có một giàn giầu,\nNhà anh có một hàng cau liên phòng[2].\nThôn Đoài thì nhớ thôn Đông,\nCau thôn Đoài nhớ giầu không thôn nào?",
      "url": "https://www.thivien.net/Nguy%E1%BB%85n-B%C3%ADnh/T%C6%B0%C6%A1ng-t%C6%B0/poem-6uN9el0F61csLvlqLVN6gw",
      "notes": [
        {
          "content": "Thôn ở phía tây.",
          "index": 1
        },
        {
          "content": "Cũng gọi là cau truyền bẹ, một giống cau thân thấp, cho quả quanh năm. Khi ăn trầu, so với giống cau cho quả theo thời vụ thì quả cau liên phòng không đẹp và không ngon bằng. Có nguồn cho rằng có tên như vậy vì giống cau này thường được trồng nhiều cây liên tục nhau thành hàng.",
          "index": 2
        }
      ]
    }
  ]
}
```
The `poems` object can be different by types. It's:
- `poems` for poems
- `proses` for proses
- `documents` for administrative documents
- `letters` for letters

Then the frontend automatically read and map to fields to use in API.
- Stimuli tab:
  - Display a table list of stimuli
  - Having a column named `Action` that having action buttons including: Detail, Edit and Delete
  - When clicking `detail`, display a dialog having full information about the author and the content of the stimuli (body content + notes)

## LINKING TO PROMPT TEMPLATE
In prompt template's prompt content, user can use placeholder in format:
[literature_stimuli_1], [literature_stimuli_2], ..
If then, before using the prompt to generate content, the  backend must select a random literature stimuli 
to fill in those placeholders.